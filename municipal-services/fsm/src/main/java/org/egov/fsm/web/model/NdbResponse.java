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
    // @JsonProperty("ResponseInfo")
	// private ResponseInfo responseInfo;

	@JsonProperty("responseHash")
	private List<Integer> responseHash;

	// @JsonProperty("Errors")
	// private List<NdbErrorMap> errors;

	@JsonProperty("errorMessage")
	private String errorMessage;

	@JsonProperty("Date")
	private LocalDate date;

	@JsonProperty("environment")
	String environment;

	@JsonProperty("messageDescription")
	String messageDescription ;

    // @JsonProperty("todaysApplications")
	// private double todaysApplications = 0;

	// @JsonProperty("noOfRecordsPushed")
	// private int noOfRecordsPushed = 0;
	
	// @JsonProperty("todaysApprovedApplications")
	// private int todaysApprovedApplications = 0;
	
	// @JsonProperty("totalApprovedApplications")
	// private int totalApprovedApplications = 0;
	
	// @JsonProperty("totalCollection")
	// private double totalCollection = 0;
}
