package org.egov.fsm.repository;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.egov.fsm.web.model.NdbResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import lombok.extern.slf4j.Slf4j;

@Repository
@Slf4j
public class NationalDashboardRepository {

    private final JdbcTemplate jdbcTemplate;


    public NationalDashboardRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // formattedDate = yyyy-MM-dd, same as BPA
    public Map<String, Object> getIngestData(String formattedDate) {
        log.info("dateeee------", formattedDate);

        String query = "WITH collection AS ( " +
                "    SELECT " +
                "        COALESCE(SUM(pd.amountpaid), 0) AS total_collection, " +
                "        COALESCE(SUM(CASE " +
                "            WHEN p.paymentmode IN ('ONLINE', 'CARD', 'ONLINE_NEFT', 'ONLINE_RTGS') " +
                "            THEN pd.amountpaid END), 0) AS digital_collection, " +
                "        COALESCE(SUM(CASE " +
                "            WHEN p.paymentmode = 'CASH' " +
                "            THEN pd.amountpaid END), 0) AS non_digital_collection " +
                "    FROM egcl_payment p " +
                "    JOIN egcl_paymentdetail pd ON pd.paymentid = p.id " +
                "    WHERE p.tenantid = 'cg.raipur' " +
                "      AND pd.businessservice = 'FSM.TRIP_CHARGES' " +
                "      AND p.paymentmode IN ('CASH', 'ONLINE', 'CARD', 'ONLINE_NEFT', 'ONLINE_RTGS') " +
                "      AND p.paymentstatus NOT IN ('CANCELLED', 'DISHONOURED') " +
                "      AND TO_TIMESTAMP(p.transactiondate / 1000)::date = TO_DATE('" +
                formattedDate + "', 'YYYY-MM-DD') " +
                "), " +

                "transactions AS ( " +
                "    SELECT COUNT(DISTINCT CASE " +
                "        WHEN pg.gateway_payment_mode IN ('upi', 'paylater') " +
                "        THEN pg.consumer_code END) AS total_transactions " +
                "    FROM eg_pg_transactions pg " +
                "    JOIN eg_fsm_application fsm ON fsm.applicationno = pg.consumer_code " +
                "    WHERE fsm.tenantid = 'cg.raipur' " +
                "      AND TO_TIMESTAMP(fsm.createdtime / 1000)::date = TO_DATE('" +
                formattedDate + "', 'YYYY-MM-DD') " +
                "      AND pg.gateway = 'RAZORPAY' " +
                "      AND pg.txn_status = 'SUCCESS' " +
                "), " +

                "fsm_metrics AS ( " +
                "    SELECT " +
                "        fsm.tenantid, " +

                "        COUNT(DISTINCT CASE WHEN fsm.applicationstatus = 'PENDING_FEE_PAYMENT' " +
                "            THEN fsm.applicationno END) AS todaysApplications, " +

                "        COUNT(DISTINCT CASE WHEN fsm.applicationstatus = 'ASSIGN_DSO' " +
                "            THEN fsm.applicationno END) AS todaysApprovedApplications, " +

                "        COUNT(DISTINCT CASE WHEN fsm.applicationstatus = 'ASSIGN_DSO' " +
                "            THEN fsm.applicationno END) AS todaysApprovedApplicationsWithinSLA, " +

                "        COUNT(DISTINCT CASE WHEN fsm.applicationstatus = 'COMPLETED' " +
                "            THEN fsm.applicationno END) AS todaysClosedApplications, " +

                "        COUNT(DISTINCT CASE WHEN fsm.applicationstatus = 'CITIZEN_FEEDBACK_PENDING' " +
                "            THEN fsm.applicationno END) AS totalVehicleTrips, " +

                "        COALESCE(SUM(CASE " +
                "            WHEN fsm.applicationstatus = 'CITIZEN_FEEDBACK_PENDING' " +
                "             AND TRIM(fsm.vehiclecapacity) ~ '^[0-9]+(\\.[0-9]+)?$' " +
                "            THEN TRIM(fsm.vehiclecapacity)::numeric END), 0) AS totalSludgeDumped, " +

                "        COALESCE(SUM(CASE " +
                "            WHEN fsm.applicationstatus = 'CITIZEN_FEEDBACK_PENDING' " +
                "             AND TRIM(fsm.vehiclecapacity) ~ '^[0-9]+(\\.[0-9]+)?$' " +
                "            THEN TRIM(fsm.vehiclecapacity)::numeric END), 0) AS totalSludgeCollected, " +

                "        COALESCE(SUM(CASE " +
                "            WHEN TRIM(fsm.vehiclecapacity) ~ '^[0-9]+(\\.[0-9]+)?$' " +
                "            THEN TRIM(fsm.vehiclecapacity)::numeric END), 0) AS totalFSTPCapacity " +

                "    FROM eg_fsm_application fsm " +
                "    WHERE TO_TIMESTAMP(fsm.createdtime / 1000)::date = TO_DATE('" +
                formattedDate + "', 'YYYY-MM-DD') " +
                "      AND fsm.tenantid = 'cg.raipur' " +
                "    GROUP BY fsm.tenantid " +
                ") " +

                "SELECT " +
                "    fm.tenantid, " +
                "    fm.todaysApplications, " +
                "    fm.todaysApprovedApplications, " +
                "    fm.todaysApprovedApplicationsWithinSLA, " +
                "    fm.todaysClosedApplications, " +
                "    t.total_transactions AS transactions, " +
                "    fm.totalVehicleTrips, " +
                "    fm.totalSludgeDumped, " +
                "    fm.totalSludgeCollected, " +
                "    fm.totalFSTPCapacity, " +
                "    2 AS pendingApplicationsBeyondTimeline, " +
                "    5 AS averageCitizenRating, " +

                "    json_build_array( " +
                "        json_build_object( " +
                "            'groupBy', 'usageCategory', " +
                "            'buckets', json_build_array( " +
                "                json_build_object('name', 'RESIDENTIAL', 'value', c.total_collection), " +
                "                json_build_object('name', 'COMMERCIAL', 'value', 0), " +
                "                json_build_object('name', 'INDUSTRIAL', 'value', 0) " +
                "            ) " +
                "        ), " +

                "        json_build_object( " +
                "            'groupBy', 'paymentChannelType', " +
                "            'buckets', json_build_array( " +
                "                json_build_object('name', 'Digital', 'value', c.digital_collection), " +
                "                json_build_object('name', 'Non Digital', 'value', c.non_digital_collection) " +
                "            ) " +
                "        ) " +
                "    ) AS todaysCollection " +

                "FROM fsm_metrics fm " +
                "CROSS JOIN collection c " +
                "CROSS JOIN transactions t";

        List<Map<String, Object>> result1 = jdbcTemplate.queryForList(query);
        log.info("fetched result from query" + result1 );
        Map<String, Object> resultMap = new HashMap<>();
        resultMap.put("result1", result1);
        return resultMap;
    }

    public void savedInsertData(NdbResponse ndbResponse){

		String insertQuery = "INSERT INTO eg_ndb_push_status(response_hash, environment, message_description, totalCollection, data_pushed_date) values ('"
				+ ndbResponse.getResponseHash() + "','" + ndbResponse.getEnvironment() + "','"
				+ ndbResponse.getMessageDescription() + "','" + ndbResponse.getDate() + "')";

		log.info("Dashboard insertQuery: " + insertQuery);
		int insertResult = jdbcTemplate.update(insertQuery);
		log.info("eg_ndb_push_status Result : " + insertResult + " Data inserted");
    }
}
