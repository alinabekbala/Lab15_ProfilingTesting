package lab15;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class TaskProcessorOptimized {

    private final PriorityBlockingQueue<Task> tasks;

    private final ConcurrentHashMap<String, String> cache = new ConcurrentHashMap<>();

    private final AtomicInteger processedCount = new AtomicInteger(0);

    private final ConcurrentLinkedQueue<Task> allTasks = new ConcurrentLinkedQueue<>();

    private volatile Map<TaskStatus, Long> cachedStatistics;
    private volatile long lastStatsUpdate = 0;
    private static final long STATS_CACHE_DURATION = 1000; 

    public TaskProcessorOptimized() {
        this.tasks = new PriorityBlockingQueue<>(
                100,
                Comparator.comparingInt(Task::getPriority).reversed()
        );
    }

    public void addTask(Task task) {
        task.setStatus(TaskStatus.PENDING);
        allTasks.add(task);
        tasks.add(task);
    }

    public Task getNextTask() {
        return tasks.poll();
    }

    public String processTask(Task task) {
        task.setStatus(TaskStatus.PROCESSING);
        long start = System.nanoTime();

        String key = task.getId();

        String result = cache.computeIfAbsent(key, k -> performHeavyComputation(task.getData()));

        task.setProcessingTime(System.nanoTime() - start);
        task.setStatus(TaskStatus.COMPLETED);
        processedCount.incrementAndGet();

        return result;
    }

    private String performHeavyComputation(String data) {
        try {
            Thread.sleep(50);  
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 1000; i++) sb.append(data.hashCode() + i);
            return sb.toString();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return "";
        }
    }

    public int getProcessedCount() {
        return processedCount.get();
    }

    public int getPendingCount() {
        return tasks.size();
    }

    public Map<TaskStatus, Long> getStatistics() {
        long now = System.currentTimeMillis();

        if (cachedStatistics != null && now - lastStatsUpdate < STATS_CACHE_DURATION) {
            return cachedStatistics;
        }

        synchronized (this) {
            if (cachedStatistics == null || now - lastStatsUpdate >= STATS_CACHE_DURATION) {

                EnumMap<TaskStatus, Long> stats = new EnumMap<>(TaskStatus.class);
                for (TaskStatus status : TaskStatus.values()) stats.put(status, 0L);

                for (Task task : allTasks) {
                    stats.computeIfPresent(task.getStatus(), (s, cnt) -> cnt + 1);
                }

                cachedStatistics = stats;
                lastStatsUpdate = now;
            }
        }

        return cachedStatistics;
    }
}
