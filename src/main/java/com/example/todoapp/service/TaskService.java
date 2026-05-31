package com.example.todoapp.service;

import com.example.todoapp.dao.TaskDao;
import com.example.todoapp.dto.TaskCreateDto;
import com.example.todoapp.dto.TaskResponseDto;
import com.example.todoapp.dto.TaskUpdateDto;
import com.example.todoapp.model.Task;

import java.util.Collection;
import java.util.Optional;
import java.util.stream.Collectors;

public class TaskService {

    private final TaskDao dao = new TaskDao();

    public TaskResponseDto createTask(TaskCreateDto dto) {
        Task task = new Task(null, dto.title(), dto.description(), false);
        Task savedTask = dao.save(task);
        return mapToDto(savedTask);
    }

    public Optional<TaskResponseDto> getTaskById(int id) {
        return dao.findById(id).map(this::mapToDto);
    }

    public Collection<TaskResponseDto> getAllTasks(boolean todoOnly) {
        Collection<Task> tasks = dao.findAll();
        if (todoOnly) {
            return tasks.stream()
                    .filter(task -> !task.done())
                    .map(this::mapToDto)
                    .collect(Collectors.toList());
        }
        return tasks.stream().map(this::mapToDto).collect(Collectors.toList());
    }

    public boolean updateTask(int id, TaskUpdateDto dto) {
        Optional<Task> existing = dao.findById(id);
        if (existing.isPresent()) {
            Task updatedTask = new Task(id, dto.title(), dto.description(), dto.done());
            dao.save(updatedTask);
            return true;
        }
        return false;
    }

    public boolean deleteById(int id) {
        return dao.deleteById(id);
    }

    private TaskResponseDto mapToDto(Task task) {
        return new TaskResponseDto(task.id(), task.title(), task.description(), task.done());
    }
}