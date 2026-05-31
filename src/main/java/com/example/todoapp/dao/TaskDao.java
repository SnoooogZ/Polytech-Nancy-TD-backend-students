package com.example.todoapp.dao;

import com.example.todoapp.model.Task;
import java.sql.*;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Optional;

public class TaskDao {

    private static final String URL = "jdbc:sqlite:todo.db";

    public TaskDao() {
        try (Connection conn = DriverManager.getConnection(URL);
             Statement stmt = conn.createStatement()) {
            String sql = "CREATE TABLE IF NOT EXISTS tasks (" +
                         "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                         "title TEXT NOT NULL, " +
                         "description TEXT, " +
                         "done BOOLEAN NOT NULL DEFAULT 0)";
            stmt.execute(sql);
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de l'initialisation de la table SQLite", e);
        }
    }

    public Task save(Task task) {
        if (task.id() == null) {
            // INSERT (Création)
            String sql = "INSERT INTO tasks(title, description, done) VALUES(?, ?, ?)";
            try (Connection conn = DriverManager.getConnection(URL);
                 PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                pstmt.setString(1, task.title());
                pstmt.setString(2, task.description());
                pstmt.setBoolean(3, task.done());
                pstmt.executeUpdate();

                try (ResultSet generatedKeys = pstmt.getGeneratedKeys()) {
                    if (generatedKeys.next()) {
                        return new Task(generatedKeys.getInt(1), task.title(), task.description(), task.done());
                    }
                }
            } catch (SQLException e) {
                throw new RuntimeException("Erreur lors de l'insertion de la tâche", e);
            }
        } else {
            // UPDATE (Modification tache)
            String sql = "UPDATE tasks SET title = ?, description = ?, done = ? WHERE id = ?";
            try (Connection conn = DriverManager.getConnection(URL);
                 PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setString(1, task.title());
                pstmt.setString(2, task.description());
                pstmt.setBoolean(3, task.done());
                pstmt.setInt(4, task.id());
                pstmt.executeUpdate();
                return task;
            } catch (SQLException e) {
                throw new RuntimeException("Erreur lors de la mise à jour de la tâche", e);
            }
        }
        return task;
    }

    public Optional<Task> findById(int id) {
        String sql = "SELECT * FROM tasks WHERE id = ?";
        try (Connection conn = DriverManager.getConnection(URL);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(new Task(
                            rs.getInt("id"),
                            rs.getString("title"),
                            rs.getString("description"),
                            rs.getBoolean("done")
                    ));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de la récupération de la tâche " + id, e);
        }
        return Optional.empty();
    }

    public Collection<Task> findAll() {
        Collection<Task> tasks = new ArrayList<>();
        String sql = "SELECT * FROM tasks";
        try (Connection conn = DriverManager.getConnection(URL);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                tasks.add(new Task(
                        rs.getInt("id"),
                        rs.getString("title"),
                        rs.getString("description"),
                        rs.getBoolean("done")
                ));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de la récupération des tâches", e);
        }
        return tasks;
    }

    public boolean deleteById(int id) {
        String sql = "DELETE FROM tasks WHERE id = ?";
        try (Connection conn = DriverManager.getConnection(URL);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de la suppression de la tâche " + id, e);
        }
    }
}