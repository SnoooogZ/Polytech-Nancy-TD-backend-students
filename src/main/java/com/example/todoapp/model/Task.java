package com.example.todoapp.model;

/**
 * Modèle représentant une tâche en Base de Données.
 */
public record Task(Integer id, String title, String description, boolean done) {
}