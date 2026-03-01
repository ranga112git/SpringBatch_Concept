package com.example.demo;

import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.configuration.annotation.EnableBatchProcessing;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.data.RepositoryItemWriter;
import org.springframework.batch.item.file.FlatFileItemReader;
import org.springframework.batch.item.file.LineMapper;
import org.springframework.batch.item.file.mapping.BeanWrapperFieldSetMapper;
import org.springframework.batch.item.file.mapping.DefaultLineMapper;
import org.springframework.batch.item.file.transform.DelimitedLineTokenizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
//@EnableBatchProcessing is a Spring annotation used to enable Spring Batch features in your application.
@EnableBatchProcessing   //"Hey Spring, this project is a Batch application. Please configure all necessary Batch infrastructure."
public class ConfigCustomer {
    //CustomerRepository is your Spring Data JPA repository. To perform database operations on the Customer table.
    private final CustomerRepository customerRepository; 
   // JobRepository is a Spring Batch internal component.
    //It is responsible for storing:
     //Job execution details
     //Step execution details
     //Job status (COMPLETED / FAILED)
       //Start time / End time
      // Restart information
    private final JobRepository jobRepository;
    //It is Spring’s transaction manager.
     //It handles: Commit,Rollback ,Transaction boundaries
    private final PlatformTransactionManager transactionManager;

    public ConfigCustomer(CustomerRepository customerRepository,
                          JobRepository jobRepository,
                          PlatformTransactionManager transactionManager) {
        this.customerRepository = customerRepository;
        this.jobRepository = jobRepository;
        this.transactionManager = transactionManager;
    }

    // ✅ Reader
    @Bean
    public FlatFileItemReader<Customer> customerReader() {
    	//FlatFileItemReader is a Spring Batch reader component.
        //It is used to: Read data from a flat file (like CSV or TXT) and convert each line into a Java object.
        FlatFileItemReader<Customer> reader = new FlatFileItemReader<>();
        
        reader.setResource(new ClassPathResource("customers.csv"));
        reader.setName("customerReader");    // Which file to read  
        reader.setLinesToSkip(1);            //Skips header row.
        reader.setLineMapper(lineMapper());  // It converts a single line into a Java object.

        return reader;
    }
    //LineMapper<Customer> is responsible for: Converting one line of a file into one Java object.
    private LineMapper<Customer> lineMapper() {
    	//DefaultLineMapper is the default implementation of LineMapper interface.  It converts one line of file → one Java object
        DefaultLineMapper<Customer> lineMapper = new DefaultLineMapper<>();
       // It is a Spring Batch class used to:  Split a line of text into fields based on a delimiter.
        DelimitedLineTokenizer tokenizer = new DelimitedLineTokenizer();
        //This tells the tokenizer: Which character separates fields.
        tokenizer.setDelimiter(",");
        //Strict mode checks: Whether number of fields in line exactly matches number of names defined.
        tokenizer.setStrict(false);
        //It assigns column names to each split value.
        tokenizer.setNames("id", "firstName", "lastName", "email",
                "contactNo", "country", "dob");

        
       // It is a Spring Batch class used to:  Convert a FieldSet into a Java Bean (Customer object).
        BeanWrapperFieldSetMapper<Customer> fieldSetMapper = new BeanWrapperFieldSetMapper<>();
       // It tells Spring: “Whenever mapping happens, create a Customer object.”
       // Why needed:: BeanWrapperFieldSetMapper does not know which object to create.
        fieldSetMapper.setTargetType(Customer.class);
       //It connects the tokenizer to the LineMapper.  You are telling: “Before creating object, first split the line using this tokenizer.”
        lineMapper.setLineTokenizer(tokenizer);
        //It connects FieldSetMapper to LineMapper.
        //You are telling:  “After splitting line into fields, use this mapper to convert fields into object.”
        lineMapper.setFieldSetMapper(fieldSetMapper);

        return lineMapper;
    }

    // ✅ Processor
    @Bean
     //CustomerProcessor is used to process each Customer object before saving.
    //What Does Processor Do? Processor is used for:  Data transformation,Validation, Filtering, Business logic
    //Real-Time Example
       //Suppose CSV contains:
           //1,nandu,ranga,nandu@gmail.com
     //Processor can:Convert name to uppercase,Validate email format,Remove invalid records,Calculate age from DOB,Encrypt sensitive data
   
    public CustomerProcessor customerProcessor() {
    	
    	//YOU must create the object using new
         //Spring will call this method
          //Spring will store whatever you return
        return new CustomerProcessor();
    }

    // ✅ Writer
    @Bean
    //RepositoryItemWriter is a Spring Batch ItemWriter implementation.It writes data using a Spring Data repository.
     //Instead of writing custom DB code, it directly calls:  customerRepository.save(customer)
    public RepositoryItemWriter<Customer> customerWriter() {
    	//You are creating the writer object. This writer: Accepts a list of items,Calls repository method,Saves them to DB
        RepositoryItemWriter<Customer> writer = new RepositoryItemWriter<>();
        

       // This is VERY important.You are injecting:CustomerRepository, Which usually extends:JpaRepository<Customer, Long>
        // So internally writer will use: customerRepository.save()
         //Without setting repository → writer doesn’t know where to save data.
        writer.setRepository(customerRepository);
        
        //This tells writer: Which method to call on repository.
        writer.setMethodName("save");
       return writer;
    }

    // ✅ Step
    @Bean
    public Step step1() {
    	
    	//jobRepository is very important.It: Stores job execution status,Stores step execution status,Maintains restartability,Tracks failed jobs,Without JobRepository → Spring Batch cannot track execution.
        return new StepBuilder("step1", jobRepository)
        		//Reader reads Customer ,Processor returns Customer
        		 //Chunk means: Process data in small batches.
                //Here: chunk size = 10  ,Meaning:Read 10 records,Process 10 records,Write 10 records,Commit transaction 
        		//transactionManager? Spring Batch needs transaction control. Transaction Manager ensures: Atomicity,Rollback on failure,Data consistency,Without transaction manager → No rollback support 
                .<Customer, Customer>chunk(10, transactionManager)
               //This connects: FlatFileItemReader<Customer>
               //It reads data from:CSV,File,Database,API
                //Reader responsibility:Only read data ,No business logic
                .reader(customerReader())
               // This connects:CustomerProcessor() method     
                //Processor responsibility:Validate data,Modify data,Transform data,Filter records
              //Example:Remove invalid emails,Convert names to uppercase,Skip duplicate records,If processor returns null: That record is skipped.
                .processor(customerProcessor())
               // This connects:RepositoryItemWriter<Customer>
                  //Writer responsibility:Save processed data into database.
                .writer(customerWriter())
                //This builds the final Step object,Without .build() → Step is not created.
                .build();
    }

    // ✅ Job
    @Bean
    //In Spring Batch:Job = Complete batch process.
     //Think like:Job = Entire Project,Step = Individual Task
    public Job job() {
    	
    	//"customer-job":This is the Job Name,Spring Batch stores this name in DB tables:BATCH_JOB_INSTANCE,BATCH_JOB_EXECUTION,This name helps:Track job execution,Restart job,Identify job in logs
    	//JobRepository:Stores job metadata,Maintains execution history,Tracks job status (COMPLETED / FAILED / STARTED),Enables restart functionality,Without JobRepository → No execution tracking
    	return new JobBuilder("customer-job", jobRepository)
    			//start(step1())
    			//This defines:Which step should run first.
               //Here: Job → Step1 
    			//If you had multiple steps:
                                    //.start(step1())
                                     //.next(step2())
    			                     //.next(step3())
                //Flow would be: Step1 → Step2 → Step3
                .start(step1())
               // This builds the final Job object.  Without .build() → Job is not created.
                .build();
    }
}