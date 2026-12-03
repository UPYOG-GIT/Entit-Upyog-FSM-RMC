package org.egov.fsm.service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.egov.common.contract.request.RequestInfo;
import org.egov.fsm.repository.NationalDashboardRepository;
import org.egov.fsm.service.config.NationalDashboardConfig;
import org.egov.fsm.web.model.IngestRequest;
import org.egov.fsm.web.model.NdbResponse;
import org.egov.fsm.web.model.Data;
import org.egov.common.contract.request.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.ToString;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class NationalDashboardService {

    NationalDashboardConfig config;
    RestTemplate restTemplate;
    NationalDashboardRepository repository;
    IngestRequest ingestRequest = new IngestRequest();

    @Autowired
    public NationalDashboardService(NationalDashboardConfig config, RestTemplate restTemplate,
            NationalDashboardRepository repository) {
        this.config = config;
        this.restTemplate = restTemplate;
        this.repository = repository;
    }

    /**
     * Runs every day using the configured cron expression. The job stays disabled
     * until
     * the FSM aggregation query and deployment credentials have been configured.
     */
    @Scheduled(cron = "0 */2 * * * *")
    public void scheduleDataPush() {
        try {
           NdbResponse ndbResponse= pushDataToNationalDashboards(config.getIngestApi());
           repository.savedInsertData(ndbResponse);
           log.info("Data Scheduler executed successfully for National Dashboard");
            // pushDataToNationalDashboard(LocalDate.now());
        } catch (Exception exception) {
            log.error("FSM National Dashboard data push failed", exception);
        }
    }

    public void pushDataToNationalDashboard(LocalDate reportDate) {
        AuthTokenResponse tokenResponse = getAuthToken();

        // List<Map<String, Object>> data = getIngestData(reportDate);
        // if (data.isEmpty()) {
        // log.info("No FSM National Dashboard data available for {}", reportDate);
        // return;
        // }

        // RequestInfo requestInfo = new RequestInfo();
        // requestInfo.setApiId("fsm-services");
        // requestInfo.setAuthToken(tokenResponse.getAccessToken());
        // requestInfo.setUserInfo(tokenResponse.getUserRequest());

        // Map<String, Object> request = new LinkedHashMap<>();
        // request.put("RequestInfo", requestInfo);
        // request.put("Data", data);

        // HttpHeaders headers = new HttpHeaders();
        // headers.setContentType(MediaType.APPLICATION_JSON);
        // ResponseEntity<String> response =
        // restTemplate.exchange(config.getIngestApi(), HttpMethod.POST,
        // new HttpEntity<>(request, headers), String.class);
        // log.info("FSM National Dashboard data push completed for {} with status {}",
        // reportDate,
        // response.getStatusCodeValue());
    }

    public NdbResponse pushDataToNationalDashboards(String apiUrl) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        LocalDate date = LocalDate.now();
        String formattedDate = date.format(formatter);

        IngestRequest bodyRequest = getIngestData(formattedDate);

        int size = bodyRequest.getIngestData().size();
        log.info("Ingested data size for date {} is {}", formattedDate, size);
        String environment = config.getEnvironment();
        if (size > 0) {

            try {
                AuthTokenResponse tokenResponse = getAuthToken();

                log.info("Token Response: {}", tokenResponse.toString());
                RequestInfo requestInfo = new RequestInfo();

                User userRequest = new User();
                // userRequest.setId(userRequest.getId());
                // userRequest.setUserName(userRequest.getUserName());
                // userRequest.setName(userRequest.getName());
                // userRequest.setType(userRequest.getType());
                // userRequest.setMobileNumber(userRequest.getMobileNumber());
                // userRequest.setEmailId(userRequest.getEmailId());
                // userRequest.setTenantId(userRequest.getTenantId());
                // userRequest.setRoles(userRequest.getRoles() != null ? userRequest.getRoles()
                // : Collections.emptyList());

                requestInfo.setApiId("fsm-services");
                requestInfo.setVer("1.0");
                requestInfo.setTs(System.currentTimeMillis());
                requestInfo.setAction("ingest");
                requestInfo.setDid("1");
                requestInfo.setKey("abcd");
                requestInfo.setMsgId("search with from and to values");
                requestInfo.setAuthToken(tokenResponse.getAccessToken());
                requestInfo.setUserInfo(userRequest);

                ingestRequest.setRequestInfo(requestInfo);

                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);

                HttpEntity<IngestRequest> requestEntity = new HttpEntity<IngestRequest>(bodyRequest, headers);

                ResponseEntity<NdbResponse> response = restTemplate.exchange(apiUrl, HttpMethod.POST,
                        requestEntity, NdbResponse.class);
                log.info("FSM National Dashboard data push completed for {} with status {}", formattedDate,
                        response.getStatusCodeValue());

                NdbResponse ndbResponse = response.getBody();
                ndbResponse.setResponseHash(ndbResponse.getResponseHash());
                ndbResponse.setDate(date);
                ndbResponse.setErrorMessage("Data pushed successfully");
                ndbResponse.setMessageDescription("FSM-Services");
                ndbResponse.setEnvironment(environment);
                return ndbResponse;

            } catch (Exception e) {
                log.error("Error while pushing data to National Dashboard for date {}", formattedDate, e);
                NdbResponse ndbResponse = new NdbResponse();
                ndbResponse.setResponseHash(ndbResponse.getResponseHash());
                ndbResponse.setDate(date);
                ndbResponse.setErrorMessage("error while pushing data to National Dashboard");
                ndbResponse.setMessageDescription("FSM-Services");
                ndbResponse.setEnvironment(environment);
                return ndbResponse;
            }

        } else{
            NdbResponse ndbResponse = new NdbResponse();
            ndbResponse.setResponseHash(ndbResponse.getResponseHash());
            ndbResponse.setDate(date);
            ndbResponse.setErrorMessage("No data available to push");
            ndbResponse.setMessageDescription("FSM-Services");
            ndbResponse.setEnvironment(environment);
            return ndbResponse;
        }

    }

    /**
     * Replace this empty result with the FSM aggregation query. Each map must
     * represent
     * one element of the NIUA Data array and include date, module, ward, ulb,
     * region,
     * state, and metrics.
     */

    public IngestRequest getIngestData(String formattedDate1) {

        List<Data> dataList = new ArrayList<>();

        IngestRequest ingestRequest = new IngestRequest();

        LocalDate date = LocalDate.parse(formattedDate1);

        String formattedDate = date.format(DateTimeFormatter.ofPattern("dd-MM-yyyy"));

        Map<String, Object> ingestDataResult = repository.getIngestData(formattedDate1);

        List<Map<String, Object>> ingestData = (List<Map<String, Object>>) ingestDataResult.get("result1");

        if (ingestData == null || ingestData.isEmpty()) {
            log.info("No FSM dashboard data found for date {}", formattedDate1);
            ingestRequest.setIngestData(dataList);
            return ingestRequest;
        }

        for (Map<String, Object> nationalDataFetch : ingestData) {

            Data data = new Data();

            // ULB details
            String ulbName = (String) nationalDataFetch.get("tenantid");

            String ulb = ulbName.trim().toLowerCase()
                    .replaceAll("\\s", "")
                    .replaceAll("-", "");

            if (!ulb.startsWith("cg.")) {
                ulb = "cg." + ulb;
            }

            data.setUlb(ulb);
            data.setDate(formattedDate);
            data.setModule("FSM");
            data.setWard("ward1");
            data.setRegion("Raipur");
            data.setState("Chhattisgarh");

            // Metrics
            HashMap<String, Object> metrics = new HashMap<>();

            metrics.put("todaysApplications",
                    nationalDataFetch.get("todaysApplications"));

            metrics.put("todaysApprovedApplications",
                    nationalDataFetch.get("todaysApprovedApplications"));

            metrics.put("todaysApprovedApplicationsWithinSLA",
                    nationalDataFetch.get("todaysApprovedApplicationsWithinSLA"));

            metrics.put("todaysClosedApplications",
                    nationalDataFetch.get("todaysClosedApplications"));

            metrics.put("transactions",
                    nationalDataFetch.get("transactions"));

            metrics.put("totalVehicleTrips",
                    nationalDataFetch.get("totalVehicleTrips"));

            metrics.put("totalSludgeDumped",
                    nationalDataFetch.get("totalSludgeDumped"));

            metrics.put("totalSludgeCollected",
                    nationalDataFetch.get("totalSludgeCollected"));

            metrics.put("totalFSTPCapacity",
                    nationalDataFetch.get("totalFSTPCapacity"));

            metrics.put("pendingApplicationsBeyondTimeline",
                    nationalDataFetch.get("pendingApplicationsBeyondTimeline"));

            metrics.put("averageCitizenRating",
                    nationalDataFetch.get("averageCitizenRating"));

            ObjectMapper objectMapper = new ObjectMapper();

            // Parse todaysCollection JSON
            List<Map<String, Object>> collectionList = new ArrayList<>();

            Object collectionObject = nationalDataFetch.get("todaysCollection");

            if (collectionObject != null) {
                try {

                    if (collectionObject instanceof String) {

                        collectionList = objectMapper.readValue(
                                (String) collectionObject,
                                new TypeReference<List<Map<String, Object>>>() {
                                });

                    } else if (collectionObject instanceof List) {

                        collectionList = (List<Map<String, Object>>) collectionObject;

                    } else {

                        // PostgreSQL PGobject JSON
                        collectionList = objectMapper.readValue(
                                collectionObject.toString(),
                                new TypeReference<List<Map<String, Object>>>() {
                                });
                    }

                } catch (Exception e) {
                    log.error("Error parsing todaysCollection JSON", e);
                }
            }

            metrics.put("todaysCollection", collectionList);

            data.setMetrics(metrics);

            dataList.add(data);
        }

        ingestRequest.setIngestData(dataList);

        return ingestRequest;
    }

    private AuthTokenResponse getAuthToken() {
        if (!StringUtils.hasText(config.getPassword())) {
            throw new IllegalStateException("egov.nationalDashboard.password must be configured");
        }

        AuthTokenResponse tokenResponse = null;
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("username", config.getUsername());
        form.add("password", config.getPassword());
        form.add("grant_type", config.getGrantType());
        form.add("scope", config.getScope());
        form.add("tenantId", config.getTenantId());
        form.add("userType", config.getType());

        log.info("STARTED GENERATING TOKEN" + form.toString());
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        try {
            ResponseEntity<AuthTokenResponse> response = restTemplate.exchange(config.getAuthApi(), HttpMethod.POST,
                    new HttpEntity<>(form, headers), AuthTokenResponse.class);
            tokenResponse = response.getBody();
        } catch (Exception e) {
            log.error("Error while generating token for National Dashboard", e);
            throw new IllegalStateException("Failed to generate National Dashboard auth token", e);
        }
        if (tokenResponse == null || !StringUtils.hasText(tokenResponse.getAccessToken())
                || tokenResponse.getUserRequest() == null) {
            throw new IllegalStateException("National Dashboard token response is incomplete");
        }
        log.info("get auth token responses: " + tokenResponse.getScope() + tokenResponse.getExpiresIn()
                + tokenResponse.getTokenType());

        log.info("TOKEN GENERATED SUCCESSFULLY" + tokenResponse.toString());
        return tokenResponse;
    }

    @Getter
    @NoArgsConstructor
    @AllArgsConstructor
    @ToString
    private static class AuthTokenResponse {
        @JsonProperty("access_token")
        private String accessToken;

        @JsonProperty("token_type")
        private String tokenType;

        @JsonProperty("scope")
        private String scope;

        @JsonProperty("expires_in")
        private String expiresIn;

        @JsonProperty("UserRequest")
        private User userRequest;
    }
}