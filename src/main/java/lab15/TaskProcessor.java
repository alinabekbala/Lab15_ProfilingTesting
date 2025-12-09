package lab15;

import java.util.*;
import java.util.concurrent.*;

public class TaskProcessor {

    private final List<Task> tasks = new ArrayList<>();
    private final Map<String, String> cache = new HashMap<>();
    private int processedCount = 0; 

    public synchronized void addTask(Task task) {
        tasks.add(task);
        try {
            Thread.sleep(10); 
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public synchronized Task getNextTask() {
        if (tasks.isEmpty()) {
            return null;
        }
        tasks.sort(Comparator.comparingInt(Task::getPriority).reversed());
        return tasks.remove(0);
    }

    public synchronized String processTask(Task task) {
        task.setStatus(TaskStatus.PROCESSING);
        long startTime = System.nanoTime();

        String cacheKey = task.getId();
        if (cache.containsKey(cacheKey)) {
            task.setStatus(TaskStatus.COMPLETED);
            processedCount++;
            return cache.get(cacheKey);
        }

        String result = performHeavyComputation(task.getData());

        cache.put(cacheKey, result);
        task.setStatus(TaskStatus.COMPLETED);
        task.setProcessingTime(System.nanoTime() - startTime);
        processedCount++; 

        return result;
    }

    private String performHeavyComputation(String data) {
        try {
            Thread.sleep(50); 
            
            StringBuilder result = new StringBuilder();
            for (int i = 0; i < 1000; i++) {
                result.append(data.hashCode() + i); 
            }
            return result.toString();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        }
    }

    public synchronized int getProcessedCount() {
        return processedCount;
    }

    public synchronized Map<TaskStatus, Long> getStatistics() {
        Map<TaskStatus, Long> stats = new HashMap<>();
        for (TaskStatus status : TaskStatus.values()) {
            long count = tasks.stream()
                    .filter(t -> t.getStatus() == status)
                    .count();
            stats.put(status, count);
        }
        return stats;
    }
}