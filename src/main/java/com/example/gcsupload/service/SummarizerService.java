package com.example.gcsupload.service;

import com.google.cloud.vertexai.VertexAI;
import com.google.cloud.vertexai.api.Content;
import com.google.cloud.vertexai.api.GenerateContentResponse;
import com.google.cloud.vertexai.api.Part;
import com.google.cloud.vertexai.generativeai.ContentMaker;
import com.google.cloud.vertexai.generativeai.GenerativeModel;
import com.google.cloud.vertexai.generativeai.PartMaker;
import java.io.IOException;

import org.springframework.beans.factory.annotation.Value;

public class SummarizerService {

    @Value("${gcs.project-id}")
    private static String projectId;

    
    public static void main(String[] args) throws IOException {
        // TODO(developer): Replace these variables before running the sample.
        String projectId = "docaipoc-476202";
        String location = "us-east4";
        String modelName = "gemini-2.0-flash-001";

        String output = quickstart(projectId, location, modelName);
        
        
        System.out.println(output);
      }

      // Analyzes the provided Multimodal input.
      public static String quickstart(String projectId, String location, String modelName)
          throws IOException {
        // Initialize client that will be used to send requests. This client only needs
        // to be created once, and can be reused for multiple requests.
        try (VertexAI vertexAI = new VertexAI(projectId, location)) {
        	
        	 String prompt = """
             		You are an information extraction assistant. You are given an employee census document in PDF format. 
             		Your task is to identify and summarize employees by their employment type and hours worked.

             		Instructions:
             		1. Extract all employees from the document.
             		2. For each employee, capture:
             		   - employee_name
             		   - employment_type (one of: FULL_TIME, SEASONAL, TERMED)
             		   - hours_per_week (numeric, if available)
             		3. Group employees by employment_type and count how many belong to each category.
             		4. Return ONLY valid JSON in the following structure:

             		{
             		  "groups": {
             		    "FULL_TIME": {
             		      "count": <number>,
             		      "employees": [
             		        {"employee_name": "<name>", "hours_per_week": <number or null>}
             		      ]
             		    },
             		    "SEASONAL": {
             		      "count": <number>,
             		      "employees": [
             		        {"employee_name": "<name>", "hours_per_week": <number or null>}
             		      ]
             		    },
             		    "TERMED": {
             		      "count": <number>,
             		      "employees": [
             		        {"employee_name": "<name>", "hours_per_week": <number or null>}
             		      ]
             		    }
             		  },
             		  "notes": [
             		    "If hours per week is missing, set it to null.",
             		    "Exclude employees whose employment type is unclear."
             		  ]
             		}

             		Do not include explanations, reasoning, or any text outside the JSON.

             		Analyze the content of the attached PDF and generate the structured JSON accordingly.
             		""";
        	
        	
          String imageUri =  "gs://kamal-docai-bucket1/uploads/64eb590e-5583-4b2e-a305-8d713ffaf127-Employee_Census_Sample.pdf";

          GenerativeModel model = new GenerativeModel(modelName, vertexAI);
			
			
			  GenerateContentResponse response =
			  model.generateContent(ContentMaker.fromMultiModalData(
			  PartMaker.fromMimeTypeAndData("application/pdf", imageUri),
			  "You are assisting an analyst who must quickly understand this document.\r\n"
			  + "\r\n" + "Task:\r\n" +
			  "1. Summarize only what is explicitly stated in the document.\r\n" +
			  "2. Focus on:\r\n" +
			  "   - Parties involved (company / member / carrier / broker).\r\n" +
			  "   - Effective dates, deadlines, time-bound requirements.\r\n" +
			  "   - Financial terms (costs, penalties, contributions, deductibles).\r\n" +
			  "   - Obligations or actions required by any party.\r\n" +
			  "   - Known risks, exclusions, limitations, or missing information that must be provided.\r\n"
			  + "\r\n" +
			  "3. Do NOT invent or assume facts that are not present in the text.\r\n" +
			  "4. If something is unclear or missing, call it out explicitly as \"Missing:\".\r\n"
			  + "\r\n" + "Output format:\r\n" +
			  "- Provide a section called \"Key Points\" as bullet points (max 8 bullets).\r\n"
			  +
			  "- Provide a section called \"Open Items\" with bullet points for what is missing, unclear, or needs follow-up.\r\n"
			  + "\r\n" + "Now summarize the following document content:" ));
			 
          
          GenerateContentResponse response1 =
     			 model.generateContent(ContentMaker.fromMultiModalData(PartMaker.fromMimeTypeAndData("application/pdf", imageUri), prompt));

          return response1.toString();
        }
      }
}
