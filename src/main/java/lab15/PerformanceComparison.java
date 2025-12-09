package lab15;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

public class PerformanceComparison {

    private static final int THREAD_COUNT = 10;
    private static final int TASKS_PER_THREAD = 1000;
    private static final int TOTAL_TASKS = THREAD_COUNT * TASKS_PER_THREAD;

    public static void main(String[] args) throws Exception {
        System.out.println("╔══════════════════════════════════════════════╗");
        System.out.println("║ СРАВНЕНИЕ ПРОИЗВОДИТЕЛЬНОСТИ ║");
        System.out.println("╚══════════════════════════════════════════════╝\n");

        System.out.println("--- Проблемная версия (synchronized) ---");
        long timeSynchronized = testProcessor(new TaskProcessor());

        System.out.println();

        System.out.println("--- Оптимизированная версия ---");
        long timeOptimized = testProcessor(new TaskProcessorOptimized());

        System.out.println("\n═══════════════════════════════════════════════");
        System.out.println("РЕЗУЛЬТАТЫ:");
        System.out.printf("Проблемная версия: %d мс%n", timeSynchronized);
        System.out.printf("Оптимизированная: %d мс%n", timeOptimized);

        double speedup = (double) timeSynchronized / timeOptimized;
        System.out.printf("Ускорение: %.2fx%n", speedup);
        System.out.println("═══════════════════════════════════════════════");
    }

    private static long testProcessor(TaskProcessor processor) throws Exception {
        long overallStart = System.currentTimeMillis();

        long addStart = System.currentTimeMillis();
        ExecutorService addExecutor = Executors.newFixedThreadPool(THREAD_COUNT);

        IntStream.range(0, THREAD_COUNT).forEach(t ->
                addExecutor.submit(() -> {
                    for (int i = 0; i < TASKS_PER_THREAD; i++) {
                        String id = "task-" + t + "-" + i;
                        int priority = TOTAL_TASKS - (t * TASKS_PER_THREAD + i);
                        processor.addTask(new Task(id, "data", priority));
                    }
                })
        );
        shutdownExecutor(addExecutor);
        long addTime = System.currentTimeMillis() - addStart;
        System.out.printf("Добавление %d задач: %d мс%n", TOTAL_TASKS, addTime);


        long processStart = System.currentTimeMillis();
        ExecutorService processExecutor = Executors.newFixedThreadPool(THREAD_COUNT);
        
        IntStream.range(0, THREAD_COUNT).forEach(t ->
                processExecutor.submit(() -> {
                    Task task;
                    while ((task = processor.getNextTask()) != null) {
                        processor.processTask(task);
                    }
                })
        );
        shutdownExecutor(processExecutor);
        long processTime = System.currentTimeMillis() - processStart;
        System.out.printf("Обработка задач: %d мс%n", processTime);

        int processedCount = processor.getProcessedCount();
        System.out.printf("Обработано: %d задач%n", processedCount);

        long overallTime = System.currentTimeMillis() - overallStart;
        System.out.printf("Общее время: %d мс%n", overallTime);
        
        return overallTime;
    }
    
    private static long testProcessor(TaskProcessorOptimized processor) throws Exception {
        long overallStart = System.currentTimeMillis();

        long addStart = System.currentTimeMillis();
        ExecutorService addExecutor = Executors.newFixedThreadPool(THREAD_COUNT);

        IntStream.range(0, THREAD_COUNT).forEach(t ->
                addExecutor.submit(() -> {
                    for (int i = 0; i < TASKS_PER_THREAD; i++) {
                        String id = "task-" + t + "-" + i;
                        int priority = TOTAL_TASKS - (t * TASKS_PER_THREAD + i);
                        processor.addTask(new Task(id, "data", priority));
                    }
                })
        );
        shutdownExecutor(addExecutor);
        long addTime = System.currentTimeMillis() - addStart;
        System.out.printf("Добавление %d задач: %d мс%n", TOTAL_TASKS, addTime);


        long processStart = System.currentTimeMillis();
        ExecutorService processExecutor = Executors.newFixedThreadPool(THREAD_COUNT);
        
        IntStream.range(0, THREAD_COUNT).forEach(t ->
                processExecutor.submit(() -> {
                    Task task;
                    while ((task = processor.getNextTask()) != null) {
                        processor.processTask(task);
                    }
                })
        );
        shutdownExecutor(processExecutor);
        long processTime = System.currentTimeMillis() - processStart;
        System.out.printf("Обработка задач: %d мс%n", processTime);

        int processedCount = processor.getProcessedCount();
        System.out.printf("Обработано: %d задач%n", processedCount);

        long overallTime = System.currentTimeMillis() - overallStart;
        System.out.printf("Общее время: %d мс%n", overallTime);
        
        return overallTime;
    }


    private static void shutdownExecutor(ExecutorService executor) {
        executor.shutdown();
        try {
            executor.awaitTermination(30, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}