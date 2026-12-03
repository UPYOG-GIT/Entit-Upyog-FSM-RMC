package org.egov.fsm.web.model;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.time.LocalDate;
import java.util.*;

@Setter 
@Getter 
@ToString 
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class NdbResponse {
  
	@JsonProperty("responseHash")
	private List<Integer> responseHash;

	@JsonProperty("errorMessage")
	private String errorMessage;

	@JsonProperty("Date")
	private LocalDate date;

	@JsonProperty("environment")
	String environment;

	@JsonProperty("messageDescription")
	String messageDescription ;
	
}
