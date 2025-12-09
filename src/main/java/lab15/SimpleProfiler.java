package lab15;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;
import java.util.concurrent.*;
import java.util.stream.IntStream;

public class SimpleProfiler {

    private static final int THREAD_COUNT = 10;
    private static final int TASKS_PER_THREAD = 1000;

    public static void profileTaskProcessor(TaskProcessor processor) {
        System.out.println("=== ПРОФИЛИРОВАНИЕ TASK PROCESSOR ===");

        long add = measureAdd(processor);
        System.out.println("Добавление задач: " + add + " мс");

        long process = measureProcess(processor);
        System.out.println("Обработка задач: " + process + " мс");

        measureCpuVsWall(process);

        System.out.println("Обработано задач: " + processor.getProcessedCount());
        System.out.println("В очереди задач: НЕТ ДАННЫХ");
        System.out.println();
    }

    public static void profileTaskProcessor(TaskProcessorOptimized processor) {
        System.out.println("=== ПРОФИЛИРОВАНИЕ TASK PROCESSOR OPTIMIZED ===");

        long add = measureAdd(processor);
        System.out.println("Добавление задач: " + add + " мс");

        long process = measureProcess(processor);
        System.out.println("Обработка задач: " + process + " мс");

        System.out.println("Обработано задач: " + processor.getProcessedCount());
        System.out.println("В очереди задач: " + processor.getPendingCount());
        System.out.println();
    }

    private static long measureAdd(Object processor) {
        long start = System.currentTimeMillis();

        ExecutorService exec = Executors.newFixedThreadPool(THREAD_COUNT);

        IntStream.range(0, THREAD_COUNT).forEach(thread ->
                exec.submit(() -> {
                    for (int i = 0; i < TASKS_PER_THREAD; i++) {
                        Task t = new Task("T-" + thread + "-" + i, "data", i % 10);

                        if (processor instanceof TaskProcessor p)
                            p.addTask(t);
                        else if (processor instanceof TaskProcessorOptimized p)
                            p.addTask(t);
                    }
                })
        );

        shutdown(exec);
        return System.currentTimeMillis() - start;
    }

    private static long measureProcess(Object processor) {
        long start = System.currentTimeMillis();

        ExecutorService exec = Executors.newFixedThreadPool(THREAD_COUNT);

        IntStream.range(0, THREAD_COUNT).forEach(thread ->
                exec.submit(() -> {
                    Task task;
                    if (processor instanceof TaskProcessor p) {
                        while ((task = p.getNextTask()) != null) {
                            p.processTask(task);
                        }
                    } else if (processor instanceof TaskProcessorOptimized p) {
                        while ((task = p.getNextTask()) != null) {
                            p.processTask(task);
                        }
                    }
                })
        );

        shutdown(exec);
        return System.currentTimeMillis() - start;
    }

    private static void measureCpuVsWall(long wallTime) {
        ThreadMXBean mx = ManagementFactory.getThreadMXBean();
        if (!mx.isThreadCpuTimeEnabled())
            mx.setThreadCpuTimeEnabled(true);

        long cpu = 0;
        for (long id : mx.getAllThreadIds()) {
            long t = mx.getThreadCpuTime(id);
            if (t > 0) cpu += t;
        }

        System.out.println("CPU Time:  " + (cpu / 1_000_000) + " мс");
        System.out.println("Wall Time: " + wallTime + " мс");
    }

    private static void shutdown(ExecutorService exec) {
        exec.shutdown();
        try {
            if (!exec.awaitTermination(300, TimeUnit.SECONDS)) { // 5 минут
                exec.shutdownNow();
            }
        } catch (InterruptedException e) {
            exec.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    public static void main(String[] args) {
        profileTaskProcessor(new TaskProcessor());
    }
}
