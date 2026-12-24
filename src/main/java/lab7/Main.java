package lab7;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import lab7.model.Book;
import lab7.model.Visitor;

import java.io.FileReader;
import java.lang.reflect.Type;
import java.sql.*;
import java.util.List;

public class Main {

    private static final String URL = "jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1";
    private static final String USER = "sa";
    private static final String PASSWORD = "";

    public static void main(String[] args) {
        try (Connection conn = DriverManager.getConnection(URL, USER, PASSWORD)) {
            System.out.println("Подключение к базе данных успешно!");

            task1And2And3(conn);
            task4(conn);
            task5And6(conn);
            task7(conn);
            task8(conn);

        } catch (Exception e) {
            System.out.println("Ошибка БД: " + e.getMessage());
        }
    }

    private static void task1And2And3(Connection conn) throws SQLException {
        System.out.println("\nЗадания 1 - 3 (Музыка) ");

        // Создание схемы и таблицы
        String createSchema = "CREATE SCHEMA IF NOT EXISTS study";
        String createTable = "CREATE TABLE IF NOT EXISTS study.music (" +
                "id INT PRIMARY KEY, " +
                "name VARCHAR(255) NOT NULL)";
        try (Statement stmt = conn.createStatement()) {
            stmt.execute(createSchema);
            stmt.execute(createTable);
        }

        // Заполнение таблицы
        String insertData = "INSERT INTO study.music (id, name) VALUES " +
                "(1, 'Bohemian Rhapsody'), (2, 'Stairway to Heaven'), (3, 'Imagine'), " +
                "(4, 'Sweet Child O Mine'), (5, 'Hey Jude'), (6, 'Hotel California'), " +
                "(7, 'Billie Jean'), (8, 'Wonderwall'), (9, 'Smells Like Teen Spirit'), " +
                "(10, 'Let It Be'), (11, 'I Want It All'), (12, 'November Rain'), " +
                "(13, 'Losing My Religion'), (14, 'One'), (15, 'With or Without You'), " +
                "(16, 'Sweet Caroline'), (17, 'Yesterday'), (18, 'Dont Stop Believin'), " +
                "(19, 'Crazy Train'), (20, 'Always')";
        try (Statement stmt = conn.createStatement()) {
            stmt.execute(insertData);
        }

        // 1. Вывод всех записей
        System.out.println("1. Все композиции:");
        String sql1 = "SELECT * FROM study.music";
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql1)) {
            while (rs.next()) {
                System.out.println(rs.getInt("id") + " | " + rs.getString("name"));
            }
        }

        // 2. Фильтрация
        System.out.println("\n2. Без m и t:");
        // LOWER переводит в нижний регистр
        // NOT LIKE - ищем отсутствие символов.
        String sql2 = "SELECT * FROM study.music WHERE LOWER(name) NOT LIKE '%m%' AND LOWER(name) NOT LIKE '%t%'";
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql2)) {
            while (rs.next()) {
                System.out.println(rs.getInt("id") + " | " + rs.getString("name"));
            }
        }

        // Задание 3. Добавление своей композиции
        String sql3 = "INSERT INTO study.music (id, name) VALUES (?, ?)";
        try (PreparedStatement pstmt = conn.prepareStatement(sql3)) {
            pstmt.setInt(1, 21);
            pstmt.setString(2, "I will always love you");
            pstmt.executeUpdate();
            System.out.println("\n3. Добавлена композиция 'I will always love you'");
        }
    }

    private static void task4(Connection conn) throws Exception {
        System.out.println("\n Задание 4 (Загрузка JSON) ");

        // Создаем таблицы (один ко многим)
        String createVisitors = "CREATE TABLE IF NOT EXISTS visitors (" +
                "id INT AUTO_INCREMENT PRIMARY KEY, " +
                "name VARCHAR(255), " +
                "surname VARCHAR(255), " +
                "phone VARCHAR(50), " +
                "subscribed BOOLEAN)";

        String createBooks = "CREATE TABLE IF NOT EXISTS books (" +
                "id INT AUTO_INCREMENT PRIMARY KEY, " +
                "visitor_id INT, " +
                "name VARCHAR(255), " +
                "author VARCHAR(255), " +
                "publishingYear INT, " +
                "isbn VARCHAR(50), " +
                "publisher VARCHAR(255), " +
                "FOREIGN KEY (visitor_id) REFERENCES visitors(id))";

        try (Statement stmt = conn.createStatement()) {
            stmt.execute(createVisitors);
            stmt.execute(createBooks);
        }

        // Читаем JSON
        Gson gson = new Gson();
        Type listType = new TypeToken<List<Visitor>>(){}.getType();
        List<Visitor> visitors = gson.fromJson(new FileReader("books.json"), listType);

        // SQL запросы для вставки
        String insertVisitor = "INSERT INTO visitors (name, surname, phone, subscribed) VALUES (?, ?, ?, ?)";
        String insertBook = "INSERT INTO books (visitor_id, name, author, publishingYear, isbn, publisher) VALUES (?, ?, ?, ?, ?, ?)";

        try (PreparedStatement pstmtV = conn.prepareStatement(insertVisitor, Statement.RETURN_GENERATED_KEYS);
             PreparedStatement pstmtB = conn.prepareStatement(insertBook)) {

            for (Visitor v : visitors) {
                // Добавляем посетителя
                pstmtV.setString(1, v.name);
                pstmtV.setString(2, v.surname);
                pstmtV.setString(3, v.phone);
                pstmtV.setBoolean(4, v.subscribed);
                pstmtV.executeUpdate();

                // Получаем сгенерированный ID посетителя (чтобы привязать книги)
                int visitorId = 0;
                try (ResultSet rs = pstmtV.getGeneratedKeys()) {
                    if (rs.next()) visitorId = rs.getInt(1);
                }

                // Добавляем его книги
                for (Book b : v.favoriteBooks) {
                    pstmtB.setInt(1, visitorId);
                    pstmtB.setString(2, b.name);
                    pstmtB.setString(3, b.author);
                    pstmtB.setInt(4, b.publishingYear);
                    pstmtB.setString(5, b.isbn);
                    pstmtB.setString(6, b.publisher);
                    pstmtB.executeUpdate();
                }
            }
        }
        System.out.println("Данные из JSON успешно загружены в БД.");
    }

    private static void task5And6(Connection conn) throws SQLException {
        System.out.println("\nЗадания 5 - 6 (Книги)");

        // Задание 5. Сортировка по году
        System.out.println("5. Книги по году издания:");
        String sql5 = "SELECT name, publishingYear FROM books ORDER BY publishingYear";
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql5)) {
            while (rs.next()) {
                System.out.println(rs.getInt("publishingYear") + " - " + rs.getString("name"));
            }
        }

        // Задание 6. Книги до 2000 года
        System.out.println("\n6. Книги до 2000 года:");
        String sql6 = "SELECT name, publishingYear FROM books WHERE publishingYear < 2000";
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql6)) {
            while (rs.next()) {
                System.out.println(rs.getInt("publishingYear") + " - " + rs.getString("name"));
            }
        }
    }

    private static void task7(Connection conn) throws SQLException {
        System.out.println("\n Задание 7 (Добавление себя) ");

        String sqlVisitor = "INSERT INTO visitors (name, surname, phone, subscribed) VALUES (?, ?, ?, ?)";
        int myId = 0;
        try (PreparedStatement pstmt = conn.prepareStatement(sqlVisitor, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setString(1, "Egor");
            pstmt.setString(2, "Abramov");
            pstmt.setString(3, "+7-999-123-45-67");
            pstmt.setBoolean(4, true);
            pstmt.executeUpdate();
            try (ResultSet rs = pstmt.getGeneratedKeys()) {
                if (rs.next()) myId = rs.getInt(1);
            }
        }

        String sqlBook = "INSERT INTO books (visitor_id, name, author, publishingYear, isbn, publisher) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement pstmt = conn.prepareStatement(sqlBook)) {
            pstmt.setInt(1, myId);
            pstmt.setString(2, "The Witcher");
            pstmt.setString(3, "Andrzej Sapkowski");
            pstmt.setInt(4, 1990);
            pstmt.setString(5, "978-0316452483");
            pstmt.setString(6, "SuperNowa");
            pstmt.executeUpdate();
        }

        // Читаем и выводим добавленные данные
        System.out.println("Добавленные данные:");
        String sqlRead = "SELECT v.name, v.surname, b.name as book_name FROM visitors v " +
                "JOIN books b ON v.id = b.visitor_id WHERE v.id = ?";
        try (PreparedStatement pstmt = conn.prepareStatement(sqlRead)) {
            pstmt.setInt(1, myId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    System.out.println("Посетитель: " + rs.getString("name") + " " + rs.getString("surname") +
                            " | Книга: " + rs.getString("book_name"));
                }
            }
        }
    }


    private static void task8(Connection conn) throws SQLException {
        System.out.println("\nЗадание 8 (Удаление) ");
        String dropBooks = "DROP TABLE IF EXISTS books";
        String dropVisitors = "DROP TABLE IF EXISTS visitors";
        try (Statement stmt = conn.createStatement()) {
            stmt.execute(dropBooks);
            stmt.execute(dropVisitors);
            System.out.println("Таблицы успешно удалены.");
        }
    }
}