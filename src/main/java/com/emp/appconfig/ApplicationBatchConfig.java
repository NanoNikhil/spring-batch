package com.emp.appconfig;

import com.emp.entity.Employees;
import com.emp.repository.EmployeesRepository;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.configuration.annotation.EnableBatchProcessing;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.data.RepositoryItemWriter;
import org.springframework.batch.item.data.builder.RepositoryItemWriterBuilder;
import org.springframework.batch.item.file.FlatFileItemReader;
import org.springframework.batch.item.file.LineMapper;
import org.springframework.batch.item.file.mapping.BeanWrapperFieldSetMapper;
import org.springframework.batch.item.file.mapping.DefaultLineMapper;
import org.springframework.batch.item.file.transform.DelimitedLineTokenizer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.task.SimpleAsyncTaskExecutor;
import org.springframework.core.task.TaskExecutor;
import org.springframework.transaction.PlatformTransactionManager;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

@Configuration
@EnableBatchProcessing
public class ApplicationBatchConfig {

    @Autowired
    private EmployeesRepository repository;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Bean
    public FlatFileItemReader<Employees> itemReader() {
        FlatFileItemReader<Employees> reader = new FlatFileItemReader<>();
        reader.setResource(new FileSystemResource("C:/Users/Nikhil/OneDrive/Desktop/employee.csv"));
        reader.setLinesToSkip(1);
        reader.setLineMapper(lineMapper());
        return reader;
    }

    @Bean
    public LineMapper<Employees> lineMapper() {
        DefaultLineMapper<Employees> lineMapper = new DefaultLineMapper<>();

        DelimitedLineTokenizer tokenizer = new DelimitedLineTokenizer();
        tokenizer.setDelimiter(",");
        tokenizer.setStrict(false);
        tokenizer.setNames("firstName", "lastName", "email", "gender", "salary", "department", "joiningDate");

        BeanWrapperFieldSetMapper<Employees> fieldSetMapper = new BeanWrapperFieldSetMapper<>() {
            @Override
            public Employees mapFieldSet(org.springframework.batch.item.file.transform.FieldSet fieldSet) {
                Employees employee = new Employees();
                employee.setFirstName(fieldSet.readString("firstName"));
                employee.setLastName(fieldSet.readString("lastName"));
                employee.setEmail(fieldSet.readString("email"));
                employee.setGender(fieldSet.readString("gender"));

                String salaryStr = fieldSet.readString("salary").replaceAll("[^\\d.]", "");
                employee.setSalary(Double.parseDouble(salaryStr));

                employee.setDepartment(fieldSet.readString("department"));

                String dateStr = fieldSet.readString("joiningDate");
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("M/d/yyyy");
                employee.setJoiningDate(LocalDate.parse(dateStr, formatter));

                return employee;
            }
        };

        lineMapper.setLineTokenizer(tokenizer);
        lineMapper.setFieldSetMapper(fieldSetMapper);

        return lineMapper;
    }

    @Bean
    public EmployeeDataProcessor processor() {
        return new EmployeeDataProcessor();
    }


    @Bean
    public RepositoryItemWriter<Employees> itemWriter() {
        return new RepositoryItemWriterBuilder<Employees>()
                .repository(repository)
                .methodName("save")
                .build();
    }


    @Bean
    public TaskExecutor taskExecutor() {
        SimpleAsyncTaskExecutor executor = new SimpleAsyncTaskExecutor();
        executor.setConcurrencyLimit(10);
        return executor;
    }


    @Bean
    public Step importEmployeesStep() {
        return new StepBuilder("ImportEmployeesStep", jobRepository)
                .<Employees, Employees>chunk(10, transactionManager)
                .reader(itemReader())
                .processor(processor())
                .writer(itemWriter())
                .taskExecutor(taskExecutor())
                .build();
    }

    @Bean
    public Job importEmployeesJob() {
        return new JobBuilder("importEmployeesJob", jobRepository)
                .start(importEmployeesStep())
                .build();
    }

}
