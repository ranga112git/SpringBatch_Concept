package com.example.demo;

import org.springframework.batch.item.ItemProcessor;
  //ItemProcessor is an interface from Spring Batch.
   //It is used in chunk-oriented processing.
    //What Does It Do? It receives data from Reader ,Applies business logic ,Sends modified data to Writer
public class CustomerProcessor implements ItemProcessor<Customer, Customer> {

    @Override
    
    //What is process() Method?
    		//public Customer process(Customer item)
               //This method is called for each record,,If CSV has 100 records: process() runs 100 times.
   public Customer process(Customer item) {
        // You can modify data here if needed
    	
    	//What Can You Do Inside process()? This is where business logic goes.
         //Examples:1))Validate Data
    			//if(item.getEmail() == null) {
    			 //   return null;  // skip record
    			//}
               //If you return null:
               //That record is skipped
                //Writer will NOT receive it
                // 2)) Modify Data
                      //item.setFirstName(item.getFirstName().toUpperCase());
    	              //return item;
    	     
    	return item;
    }
}