package elo.remuneration_batch;

import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.job.parameters.RunIdIncrementer;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.infrastructure.item.ItemReader;
import org.springframework.batch.infrastructure.item.ItemWriter;
import org.springframework.batch.infrastructure.item.database.BeanPropertyItemSqlParameterSourceProvider;
import org.springframework.batch.infrastructure.item.database.JdbcBatchItemWriter;
import org.springframework.batch.infrastructure.item.database.builder.JdbcBatchItemWriterBuilder;
import org.springframework.batch.infrastructure.item.file.FlatFileItemReader;
import org.springframework.batch.infrastructure.item.file.builder.FlatFileItemReaderBuilder;
import org.springframework.batch.infrastructure.item.support.CompositeItemWriter;
import org.springframework.batch.infrastructure.item.support.builder.CompositeItemWriterBuilder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.core.io.ClassPathResource;
import org.springframework.transaction.PlatformTransactionManager;

import javax.sql.DataSource;
import java.util.List;

@Configuration
@EnableAutoConfiguration
public class BatchConfiguration {

    @Qualifier("transactionManagerJta")
    @Autowired
    private PlatformTransactionManager transactionManager;

    @Bean
    public Job job(JobRepository jobRepository, Step step, JobCompletionNotificationListener listener) {
        return new JobBuilder("myJob", jobRepository)
                .listener(listener)
                .start(step)
                .incrementer(new RunIdIncrementer())
                .build();
    }

    @Bean
    public Step step(JobRepository jobRepository,
                     ItemReader<Person> reader, PersonItemProcessor processor,
                     @Qualifier("writer") ItemWriter<Person> writer) {
        return new StepBuilder("myStep", jobRepository)
                .<Person, Person>chunk(50)
                .transactionManager(transactionManager)
                .reader(reader)
                .processor(processor)
                .writer(writer)
                .build();
    }

    @Bean
    public ItemReader<Person> reader() {
        return new FlatFileItemReaderBuilder<Person>()
                .name("personItemReader")
                .resource(new ClassPathResource("sample-data.csv"))
                .delimited()
                .names("firstName", "lastName")
                .targetType(Person.class)
                .build();
    }

    @Bean
    public PersonItemProcessor processor() {
        return new PersonItemProcessor();
    }

//    @Bean
//    public JdbcBatchItemWriter<Person> writer(@Qualifier("app1DS") DataSource dataSource) {
//        return new JdbcBatchItemWriterBuilder<Person>()
//                .sql("INSERT INTO people (first_name, last_name) VALUES (:firstName, :lastName)")
//                .dataSource(dataSource)
//                .beanMapped()
//                .build();
//    }

    @Bean
    public ItemWriter<Person> writer(
            @Qualifier("writerApp1") ItemWriter<Person> writerApp1,
            @Qualifier("writerApp2") ItemWriter<Person> writerApp2) {
        return new CompositeItemWriterBuilder<Person>()
                .delegates(List.of(writerApp1, writerApp2))
                .build();

    }

    @Primary
    @Bean
    public ItemWriter<Person> writerApp1(@Qualifier("app1DS") DataSource dataSource) {
        return new JdbcBatchItemWriterBuilder<Person>()
                .dataSource(dataSource)
                .sql("INSERT INTO people (first_name, last_name) VALUES (:firstName, :lastName)")
                .beanMapped()
                .build();
    }

    @Bean
    public ItemWriter<Person> writerApp2(@Qualifier("app2DS") DataSource dataSource) {
        return new JdbcBatchItemWriterBuilder<Person>()
                .dataSource(dataSource)
                .sql("INSERT INTO people (first_name, last_name) VALUES (:firstName, :lastName)")
                .beanMapped()
                .build();
    }
}
