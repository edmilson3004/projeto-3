// ===================================================================
// ARQUIVO: src/com/taskboard/model/Status.java
// Define os status possíveis para uma tarefa.
// ===================================================================
package com.taskboard.model;

public enum Status {
    PENDENTE,
    EM_ANDAMENTO,
    CONCLUIDA
}

// ===================================================================
// ARQUIVO: src/com/taskboard/model/Task.java
// Representa a estrutura de uma tarefa.
// ===================================================================
package com.taskboard.model;

public class Task {
    private long id;
    private String titulo;
    private String descricao;
    private Status status;

    public Task(long id, String titulo, String descricao) {
        this.id = id;
        this.titulo = titulo;
        this.descricao = descricao;
        this.status = Status.PENDENTE; // Nova tarefa sempre começa como pendente
    }

    // Getters
    public long getId() { return id; }
    public String getTitulo() { return titulo; }
    public String getDescricao() { return descricao; }
    public Status getStatus() { return status; }

    // Setters
    public void setStatus(Status status) {
        this.status = status;
    }
    
    @Override
    public String toString() {
        return "Task ID: " + id + "\n" +
               "  Título: " + titulo + "\n" +
               "  Descrição: " + descricao + "\n" +
               "  Status: " + status + "\n";
    }
}

// ===================================================================
// ARQUIVO: src/com/taskboard/repository/TaskRepository.java
// Interface (contrato) para o repositório de tarefas.
// ===================================================================
package com.taskboard.repository;

import com.taskboard.model.Task;
import java.util.List;
import java.util.Optional;

public interface TaskRepository {
    Task save(Task task);
    Optional<Task> findById(long id);
    List<Task> findAll();
    void deleteById(long id);
}

// ===================================================================
// ARQUIVO: src/com/taskboard/repository/InMemoryTaskRepository.java
// Implementação do repositório que usa uma lista em memória.
// ===================================================================
package com.taskboard.repository;

import com.taskboard.model.Task;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

public class InMemoryTaskRepository implements TaskRepository {
    private final List<Task> tasks = new ArrayList<>();
    private final AtomicLong idCounter = new AtomicLong(); // Garante IDs únicos

    @Override
    public Task save(Task task) {
        if (task.getId() == 0) {
            long newId = idCounter.incrementAndGet();
            Task newTask = new Task(newId, task.getTitulo(), task.getDescricao());
            newTask.setStatus(task.getStatus());
            tasks.add(newTask);
            return newTask;
        } else {
            findById(task.getId()).ifPresent(existingTask -> {
                tasks.remove(existingTask);
                tasks.add(task);
            });
            return task;
        }
    }

    @Override
    public Optional<Task> findById(long id) {
        return tasks.stream()
                .filter(t -> t.getId() == id)
                .findFirst();
    }

    @Override
    public List<Task> findAll() {
        return new ArrayList<>(tasks);
    }

    @Override
    public void deleteById(long id) {
        tasks.removeIf(t -> t.getId() == id);
    }
}

// ===================================================================
// ARQUIVO: src/com/taskboard/service/TaskService.java
// Contém a lógica de negócio da aplicação.
// ===================================================================
package com.taskboard.service;

import com.taskboard.model.Status;
import com.taskboard.model.Task;
import com.taskboard.repository.TaskRepository;

import java.util.List;
import java.util.Optional;

public class TaskService {
    private final TaskRepository taskRepository;

    public TaskService(TaskRepository taskRepository) {
        this.taskRepository = taskRepository;
    }

    public Task createTask(String titulo, String descricao) {
        Task task = new Task(0, titulo, descricao);
        return taskRepository.save(task);
    }

    public List<Task> getAllTasks() {
        return taskRepository.findAll();
    }

    public Optional<Task> getTaskById(long id) {
        return taskRepository.findById(id);
    }
    
    public boolean updateTaskStatus(long id, Status newStatus) {
        Optional<Task> taskOptional = taskRepository.findById(id);
        if (taskOptional.isPresent()) {
            Task task = taskOptional.get();
            task.setStatus(newStatus);
            taskRepository.save(task);
            return true;
        }
        return false;
    }

    public boolean deleteTask(long id) {
        if (taskRepository.findById(id).isPresent()) {
            taskRepository.deleteById(id);
            return true;
        }
        return false;
    }
}

// ===================================================================
// ARQUIVO: src/com/taskboard/Main.java
// Ponto de entrada da aplicação e interface com o usuário no terminal.
// ===================================================================
package com.taskboard;

import com.taskboard.model.Status;
import com.taskboard.model.Task;
import com.taskboard.repository.InMemoryTaskRepository;
import com.taskboard.repository.TaskRepository;
import com.taskboard.service.TaskService;

import java.util.InputMismatchException;
import java.util.List;
import java.util.Scanner;

public class Main {
    private static final Scanner scanner = new Scanner(System.in);
    private static final TaskService taskService;

    static {
        TaskRepository repository = new InMemoryTaskRepository();
        taskService = new TaskService(repository);
    }

    public static void main(String[] args) {
        while (true) {
            displayMenu();
            try {
                int choice = scanner.nextInt();
                scanner.nextLine();

                switch (choice) {
                    case 1: handleCreateTask(); break;
                    case 2: handleViewTasks(); break;
                    case 3: handleUpdateTask(); break;
                    case 4: handleDeleteTask(); break;
                    case 5:
                        System.out.println("Saindo... Obrigado por usar o Task Board!");
                        return;
                    default:
                        System.out.println("Opção inválida. Tente novamente.");
                }
            } catch (InputMismatchException e) {
                System.out.println("Entrada inválida. Por favor, digite um número.");
                scanner.nextLine();
            }
        }
    }

    private static void displayMenu() {
        System.out.println("\n--- TASK BOARD ---");
        System.out.println("1. Criar Nova Tarefa");
        System.out.println("2. Visualizar Todas as Tarefas");
        System.out.println("3. Atualizar Status da Tarefa");
        System.out.println("4. Deletar Tarefa");
        System.out.println("5. Sair");
        System.out.print("Escolha uma opção: ");
    }

    private static void handleCreateTask() {
        System.out.print("Digite o título da tarefa: ");
        String titulo = scanner.nextLine();
        System.out.print("Digite a descrição da tarefa: ");
        String descricao = scanner.nextLine();
        Task newTask = taskService.createTask(titulo, descricao);
        System.out.println("Tarefa criada com sucesso! ID: " + newTask.getId());
    }

    private static void handleViewTasks() {
        List<Task> tasks = taskService.getAllTasks();
        if (tasks.isEmpty()) {
            System.out.println("Nenhuma tarefa encontrada.");
        } else {
            System.out.println("\n--- LISTA DE TAREFAS ---");
            tasks.forEach(System.out::println);
        }
    }
    
    private static void handleUpdateTask() {
        System.out.print("Digite o ID da tarefa para atualizar: ");
        long id = scanner.nextLong();
        scanner.nextLine();

        System.out.println("Escolha o novo status:");
        for (Status s : Status.values()) {
            System.out.println((s.ordinal() + 1) + ". " + s.name());
        }
        System.out.print("Opção: ");
        int statusChoice = scanner.nextInt();
        scanner.nextLine();
        
        if (statusChoice < 1 || statusChoice > Status.values().length) {
            System.out.println("Status inválido.");
            return;
        }

        Status newStatus = Status.values()[statusChoice - 1];
        if (taskService.updateTaskStatus(id, newStatus)) {
            System.out.println("Status da tarefa atualizado com sucesso!");
        } else {
            System.out.println("Tarefa com ID " + id + " não encontrada.");
        }
    }

    private static void handleDeleteTask() {
        System.out.print("Digite o ID da tarefa para deletar: ");
        long id = scanner.nextLong();
        scanner.nextLine();
        if (taskService.deleteTask(id)) {
            System.out.println("Tarefa deletada com sucesso!");
        } else {
            System.out.println("Tarefa com ID " + id + " não encontrada.");
        }
    }
}
