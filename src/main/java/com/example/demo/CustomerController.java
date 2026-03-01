package com.example.demo;

import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;


@RestController
public class CustomerController {
	//JobLauncher is an interface from Spring Batch.
       //    ==>>>>It is used to start a Job programmatically,Without JobLauncher → Job will not run manually.
    private final JobLauncher jobLauncher;
    //Job is an interface from Spring Batch.
     //It represents:The complete batch process.
   // Example:customer-job
   //That is your Job.
    private final Job job;

    public CustomerController(JobLauncher jobLauncher, Job job) {
        this.jobLauncher = jobLauncher;
        this.job = job;
    }

    @GetMapping("/customers")
    public String loadCsvData() throws Exception {
    	//JobParameters is a class from Spring Batch.
         //It is used to pass parameters to a Job at runtime.
         //It makes each Job execution unique.
     //Very important rule: Spring Batch does NOT allow the same Job to run again with the same parameters.
    	
    	//new JobParametersBuilder()==>>This is a helper class used to: Build JobParameters object ,Add parameters easily
        //Because JobParameters is immutable (cannot modify once created). So we use Builder pattern.
         JobParameters jobParameters =
                new JobParametersBuilder()  // "startAt" is a Parameter name.
                                             //You can use any name :"fileName" ,"date" ,"userId"
                                       .addLong("startAt", System.currentTimeMillis())
                                      // System.currentTimeMillis() :This generates: Current timestamp (unique value)
                                    // Example:  1709300000000
                                       
                                       //.toJobParameters() This converts Builder into actual JobParameters object.
                                       //Now it becomes immutable.
                        .toJobParameters();
         //This starts the job.Internally what happens: Spring checks if job instance exists
                                                       //If parameters are new → create new JobInstance
                                                       //Create JobExecution
                                                       //Start Step
                                                       //Store metadata in DB
         
        // JobParameters are used to pass runtime parameters to a Spring Batch job.
         //Each job instance is uniquely identified by its name and parameters. 
         //If the same parameters are used again, Spring Batch will not create a new job instance. 
         //Therefore, a unique parameter such as current timestamp is usually added to allow multiple executions.
        jobLauncher.run(job, jobParameters);

        return "Batch Job Started...";
    }
}