package lab15;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.RepeatedTest;

import java.util.concurrent.*;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

public class TaskProcessorTest {

    private TaskProcessorOptimized optimizedProcessor;

    @BeforeEach
    public void setup() {
        optimizedProcessor = new TaskProcessorOptimized();
    }

    @Test
    @DisplayName("Тест базовой функциональности (извлечение)")
    public void testBasicFunctionality() {
        Task task = new Task("task-1", "data", 5);
        optimizedProcessor.addTask(task);

        Task retrieved = optimizedProcessor.getNextTask();
        assertNotNull(retrieved);
        assertEquals("task-1", retrieved.getId());
    }

    @Test
    @DisplayName("Тест приоритетов задач")
    public void testTaskPriority() {
        optimizedProcessor.addTask(new Task("P1", "data", 1));   
        optimizedProcessor.addTask(new Task("P10", "data", 10)); 
        optimizedProcessor.addTask(new Task("P5", "data", 5));

        assertEquals("P10", optimizedProcessor.getNextTask().getId());
        assertEquals("P5", optimizedProcessor.getNextTask().getId());
        assertEquals("P1", optimizedProcessor.getNextTask().getId());
    }

    @Test
    @DisplayName("Тест параллельного добавления задач")
    public void testConcurrentAddTasks() throws InterruptedException {
        int threadCount = 10;
        int tasksPerThread = 100;
        int totalTasks = threadCount * tasksPerThread;

        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);

        for (int t = 0; t < threadCount; t++) {
            executor.submit(() -> {
                try {
                    for (int i = 0; i < tasksPerThread; i++) {
                        optimizedProcessor.addTask(
                                new Task("t" + Thread.currentThread().getId() + "-" + i,
                                        "data", 1)
                        );
                    }
                } finally {
                    latch.countDown();
                }
            });
        }

        assertTrue(latch.await(5, TimeUnit.SECONDS));
        executor.shutdownNow();

        assertEquals(totalTasks, optimizedProcessor.getPendingCount());
    }

    @Test
    @DisplayName("Тест обработки задач")
    public void testTaskProcessing() {
        Task task = new Task("task-1", "data", 5);
        optimizedProcessor.addTask(task);

        optimizedProcessor.processTask(task);

        assertEquals(TaskStatus.COMPLETED, task.getStatus());
        assertEquals(1, optimizedProcessor.getProcessedCount());
    }

    @Test
    @Timeout(value = 5, unit = TimeUnit.SECONDS)
    @DisplayName("Тест отсутствия deadlock (одновременное добавление/извлечение)")
    public void testNoDeadlock() throws InterruptedException {
        int threadCount = 10;
        int tasksToProcess = 100;

        IntStream.range(0, tasksToProcess).forEach(i ->
                optimizedProcessor.addTask(new Task("initial-" + i, "data", 1))
        );

        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);

        IntStream.range(0, threadCount).forEach(t ->
                executor.submit(() -> {
                    try {
                        optimizedProcessor.addTask(new Task("new-" + t, "data", 5));
                        Task task;
                        while ((task = optimizedProcessor.getNextTask()) != null) {
                            optimizedProcessor.processTask(task);
                        }
                    } finally {
                        latch.countDown();
                    }
                })
        );

        assertTrue(latch.await(5, TimeUnit.SECONDS));
        executor.shutdownNow();
    }

    @RepeatedTest(50) 
    @DisplayName("Стресс-тест thread safety")
    public void stressTestThreadSafety() throws InterruptedException {
        int totalTasks = 1000;
        int threadCount = 20;

        ExecutorService addExecutor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch addLatch = new CountDownLatch(totalTasks);

        IntStream.range(0, totalTasks).forEach(i ->
                addExecutor.submit(() -> {
                    optimizedProcessor.addTask(new Task("t" + i, "data", 1));
                    addLatch.countDown();
                })
        );

        assertTrue(addLatch.await(10, TimeUnit.SECONDS));
        shutdownExecutor(addExecutor);

        ExecutorService processExecutor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch processLatch = new CountDownLatch(threadCount);

        IntStream.range(0, threadCount).forEach(t ->
                processExecutor.submit(() -> {
                    try {
                        Task task;
                        while ((task = optimizedProcessor.getNextTask()) != null) {
                            optimizedProcessor.processTask(task);
                        }
                    } finally {
                        processLatch.countDown();
                    }
                })
        );

        assertTrue(processLatch.await(30, TimeUnit.SECONDS));
        shutdownExecutor(processExecutor);

        assertEquals(totalTasks, optimizedProcessor.getProcessedCount());
    }

    @Test
    @DisplayName("Тест кэширования")
    public void testCaching() {
        Task task1 = new Task("CACHE-ID", "heavy data", 5);
        Task task2 = new Task("CACHE-ID", "heavy data", 5);

        optimizedProcessor.addTask(task1);
        optimizedProcessor.getNextTask();
        optimizedProcessor.processTask(task1);
        long time1 = task1.getProcessingTime();

        optimizedProcessor.addTask(task2);
        optimizedProcessor.getNextTask();
        optimizedProcessor.processTask(task2);
        long time2 = task2.getProcessingTime();

        assertTrue(time2 < time1 / 10,
                "Второй проход должен быть значительно быстрее за счёт кэша");
    }

    private void shutdownExecutor(ExecutorService executor) {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(30, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
