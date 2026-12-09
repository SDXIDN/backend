package com.course.booking.importer;

import com.course.booking.customer.CustomerEntity;
import com.course.booking.customer.CustomerRepository;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.launch.support.TaskExecutorJobLauncher;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.data.RepositoryItemWriter;
import org.springframework.batch.item.data.builder.RepositoryItemWriterBuilder;
import org.springframework.batch.item.file.FlatFileItemReader;
import org.springframework.batch.item.file.FlatFileParseException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.task.SimpleAsyncTaskExecutor;
import org.springframework.transaction.PlatformTransactionManager;

/** Job імпорту клієнтів із CSV: reader -> processor -> writer, chunk-oriented (ЛР11 п.6). */
@Configuration
public class ImportBatchConfig {

    /**
     * Асинхронний запуск: launcher одразу повертає JobExecution, а job іде у власному потоці.
     * Завдяки цьому REST відповідає 202 і не чекає завершення імпорту (п.10).
     */
    @Bean(name = "importJobLauncher")
    public TaskExecutorJobLauncher importJobLauncher(JobRepository jobRepository) throws Exception {
        TaskExecutorJobLauncher launcher = new TaskExecutorJobLauncher();
        launcher.setJobRepository(jobRepository);
        launcher.setTaskExecutor(new SimpleAsyncTaskExecutor("import-"));
        launcher.afterPropertiesSet();
        return launcher;
    }

    @Bean
    @StepScope
    public FlatFileItemReader<CustomerCsvRow> customerCsvReader(@Value("#{jobParameters['filePath']}") String filePath) {
        FlatFileItemReader<CustomerCsvRow> reader = new FlatFileItemReader<>();
        reader.setName("customerCsvReader");
        reader.setResource(new FileSystemResource(filePath));
        reader.setEncoding("UTF-8");
        reader.setLinesToSkip(1);
        reader.setLineMapper(new CustomerLineMapper());
        return reader;
    }

    @Bean
    public RepositoryItemWriter<CustomerEntity> customerWriter(CustomerRepository customerRepository) {
        return new RepositoryItemWriterBuilder<CustomerEntity>()
                .repository(customerRepository)
                .methodName("save")
                .build();
    }

    @Bean
    public Step importCustomersStep(JobRepository jobRepository,
                                    PlatformTransactionManager transactionManager,
                                    FlatFileItemReader<CustomerCsvRow> customerCsvReader,
                                    CustomerImportProcessor customerImportProcessor,
                                    RepositoryItemWriter<CustomerEntity> customerWriter,
                                    ImportSkipListener skipListener,
                                    ImportProperties properties) {
        return new StepBuilder("importCustomersStep", jobRepository)
                .<CustomerCsvRow, CustomerEntity>chunk(properties.chunkSize(), transactionManager)
                .reader(customerCsvReader)
                .processor(customerImportProcessor)
                .writer(customerWriter)
                .faultTolerant()
                .skip(InvalidRowException.class)
                .skip(FlatFileParseException.class)
                .skipLimit(properties.skipLimit())
                .listener(skipListener)
                .build();
    }

    @Bean
    public Job importCustomersJob(JobRepository jobRepository, Step importCustomersStep,
                                  ImportIdentityListener identityListener) {
        return new JobBuilder("importCustomersJob", jobRepository)
                .listener(identityListener)
                .start(importCustomersStep)
                .build();
    }
}
