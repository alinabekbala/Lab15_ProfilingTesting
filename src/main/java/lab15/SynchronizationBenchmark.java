package lab15;

import org.openjdk.jmh.annotations.*;
import org.openjdk.jmh.runner.Runner;
import org.openjdk.jmh.runner.RunnerException;
import org.openjdk.jmh.runner.options.Options;
import org.openjdk.jmh.runner.options.OptionsBuilder;

import java.util.concurrent.TimeUnit;

@State(Scope.Benchmark)
@BenchmarkMode(Mode.AverageTime) 
@OutputTimeUnit(TimeUnit.MICROSECONDS) 
@Warmup(iterations = 3, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(1)
public class SynchronizationBenchmark {

    private TaskProcessor synchronizedProcessor;
    private TaskProcessorOptimized optimizedProcessor;
    
    private Task taskToAdd;
    private Task taskToProcess;

    private static final int OPERATIONS = 100;

    @Setup(Level.Trial) 
    public void setup() {
        synchronizedProcessor = new TaskProcessor();
        optimizedProcessor = new TaskProcessorOptimized();
        
        for (int i = 0; i < OPERATIONS; i++) {
            synchronizedProcessor.addTask(new Task("sync-task-" + i, "data-" + i, i % 10)); 
            optimizedProcessor.addTask(new Task("opt-task-" + i, "data-" + i, i % 10)); 
        }
        
        taskToAdd = new Task("test-add", "test-data", 5);
        
        taskToProcess = synchronizedProcessor.getNextTask(); 
    }
    
    @Benchmark
    public void testSynchronizedAddTask() {
        synchronizedProcessor.addTask(taskToAdd); 
    }
    
    @Benchmark
    public void testOptimizedAddTask() {
        optimizedProcessor.addTask(taskToAdd);
    }

    @Benchmark
    public void testSynchronizedProcessTask() {
        if (taskToProcess != null) {
            synchronizedProcessor.processTask(taskToProcess);
        }
    }

    @Benchmark
    public void testOptimizedProcessTask() {
        if (taskToProcess != null) {
            optimizedProcessor.processTask(taskToProcess);
        }
    }
    
    public static void main(String[] args) throws RunnerException {
         Options opt = new OptionsBuilder()
                .include(SynchronizationBenchmark.class.getSimpleName())
                .build();
        new Runner(opt).run();
    }
}