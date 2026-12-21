package org.egov.fsm.repository.querybuilder;

import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;
import org.egov.common.contract.request.RequestInfo;

import org.egov.fsm.config.FSMConfiguration;
import org.egov.fsm.web.model.FSMSearchCriteria;
import org.egov.fsm.web.model.NdbResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import lombok.extern.slf4j.Slf4j;

@Component
@Slf4j
public class FSMQueryBuilder {

	@Autowired
	private FSMConfiguration config;

	private static final String QUERY = "select count(*) OVER() AS full_count,fsm.*,fsm_address.*,fsm_geo.*,fsm_pit.*,fsm.id as fsm_id, fsm.createdby as fsm_createdby,"
			+ "  fsm.lastmodifiedby as fsm_lastmodifiedby, fsm.createdtime as fsm_createdtime, fsm.lastmodifiedtime as fsm_lastmodifiedtime,"
			+ "	 fsm.additionaldetails,fsm_address.id as fsm_address_id, fsm_address.additionaldetails as addressAdditionalDetails, fsm_geo.id as fsm_geo_id,"
			+ "	 fsm_pit.id as fsm_pit_id, fsm_pit.additionalDetails as fsm_pit_additionalDetails "
			+ "	 FROM eg_fsm_application fsm"
			+ "	 INNER JOIN   eg_fsm_address fsm_address on fsm_address.fsm_id = fsm.id"
			+ "	 LEFT OUTER JOIN  eg_fsm_geolocation fsm_geo on fsm_geo.address_id = fsm_address.id"
			+ "	 LEFT OUTER JOIN  eg_fsm_pit_detail fsm_pit on fsm_pit.fsm_id = fsm.id";

	private static final String dashboardSearchQuery = "SELECT counts.completed, counts.progress, counts.feedback_pending, counts.driver_assigned, counts.pending, counts.Total"
			+ " FROM (SELECT COUNT(CASE WHEN fsm.applicationstatus != 'PENDING_FEE_PAYMENT' THEN 1 END) AS Total,"
			+ " COUNT(CASE WHEN fsm.applicationstatus = 'COMPLETED' THEN 1 END) AS completed,"
			+ " COUNT(CASE WHEN fsm.applicationstatus IN ('PENDING_WORK_START_BY_DRIVER') THEN 1 END) AS driver_assigned,"
			+ " COUNT(CASE WHEN fsm.applicationstatus IN ('PENDING_WORK_COMPLETE') THEN 1 END) AS progress,"
			+ " COUNT(CASE WHEN fsm.applicationstatus = 'CITIZEN_FEEDBACK_PENDING' THEN 1 END) AS feedback_pending,"
			+ " COUNT(CASE WHEN fsm.applicationstatus IN ('ASSIGN_DSO','ASSIGN_DRIVER') THEN 1 END) AS pending"
			+ " FROM eg_fsm_application fsm WHERE tenantId!='cg.citya') AS counts ";

	private static final String PAGINATION_WRAPPER = "{} {orderby} {pagination}";

	public static final String GET_PERIODIC_ELGIABLE_APPLICATIONS = "select applicationno from eg_fsm_application ";

	public static final String GET_UNIQUE_TENANTS = "select distinct(tenantid) from eg_fsm_application";

	public static final String GET_APPLICATION_LIST = "select applicationno from eg_fsm_application where oldapplicationno=? and tenantid=?";

	public static final String GET_VEHICLE_TRIPS_LIST = "SELECT * FROM eg_vehicle_trip_detail WHERE referenceno= ? and status='ACTIVE' order by createdtime desc ";

	public static final String GET_WAITING_FOR_DISPOSAL_VEHICLE_TRIPS_LIST = "SELECT * FROM eg_vehicle_trip_detail WHERE trip_id IN ( SELECT id FROM eg_vehicle_trip WHERE applicationstatus = 'WAITING_FOR_DISPOSAL')AND status = 'ACTIVE' AND referenceno = ? ORDER BY createdtime DESC ";

    public static final String completedApplicationsQuery = " select count(*) OVER() AS full_count,fsm.*,fsm_address.*,fsm_geo.*,fsm_pit.*,fsm.id as fsm_id, fsm.createdby as fsm_createdby,"
			+ "  fsm.lastmodifiedby as fsm_lastmodifiedby, fsm.createdtime as fsm_createdtime, fsm.lastmodifiedtime as fsm_lastmodifiedtime,"
			+ "	 fsm.additionaldetails,fsm_address.id as fsm_address_id, fsm_address.additionaldetails as addressAdditionalDetails, fsm_geo.id as fsm_geo_id,"
			+ "	 fsm_pit.id as fsm_pit_id, fsm_pit.additionalDetails as fsm_pit_additionalDetails "
			+ "	 FROM eg_fsm_application fsm"
			+ "	 INNER JOIN   eg_fsm_address fsm_address on fsm_address.fsm_id = fsm.id"
			+ "	 LEFT OUTER JOIN  eg_fsm_geolocation fsm_geo on fsm_geo.address_id = fsm_address.id"
			+ "	 LEFT OUTER JOIN  eg_fsm_pit_detail fsm_pit on fsm_pit.fsm_id = fsm.id"
                        + "      INNER JOIN eg_driver fsm_driver on fsm_driver.id = fsm.driver_id"
                        + "      INNER JOIN eg_user fsm_user on fsm_user.uuid = fsm_driver.owner_id";


	public String getFsmQuery(String formattedDate) {
		 String fsmquery = "WITH collection AS ( " +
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
	return fsmquery;
	}			

	public String getFSMSearchQuery(FSMSearchCriteria criteria, String dsoId, List<Object> preparedStmtList) {

		StringBuilder builder = new StringBuilder(QUERY);
		if (criteria.getTenantId() != null) {
			if (criteria.getTenantId().split("\\.").length == 1) {
				addClauseIfRequired(preparedStmtList, builder);
				builder.append(" fsm.tenantid like ?");
				preparedStmtList.add('%' + criteria.getTenantId() + '%');
			} else {
				addClauseIfRequired(preparedStmtList, builder);
				builder.append(" fsm.tenantid=? ");
				preparedStmtList.add(criteria.getTenantId());
			}
		}
		/*
		 * Enable part search by application number of fsm application
		 */
		List<String> applicationNumber = criteria.getApplicationNos();
		if (!CollectionUtils.isEmpty(applicationNumber) && (applicationNumber.stream()
				.filter(checkappnumber -> checkappnumber.length() > 0).findFirst().orElse(null) != null)) {
			boolean flag = false;
			addClauseIfRequired(preparedStmtList, builder);
			builder.append(" ( ");
			for (String applicationno : applicationNumber) {

				if (flag)
					builder.append(" OR ");
				builder.append(" UPPER(fsm.applicationNo) like ?");
				preparedStmtList.add('%' + org.apache.commons.lang3.StringUtils.upperCase(applicationno) + '%');
				builder.append(" ESCAPE '_' ");
				flag = true;

			}
			builder.append(" ) ");
		}

		List<String> applicationStatus = criteria.getApplicationStatus();
		if (!CollectionUtils.isEmpty(applicationStatus)) {
			addClauseIfRequired(preparedStmtList, builder);
			builder.append(" fsm.applicationStatus IN (").append(createQuery(applicationStatus)).append(")");
			addToPreparedStatement(preparedStmtList, applicationStatus);
		}

		List<String> locality = criteria.getLocality();
		if (!CollectionUtils.isEmpty(locality)) {
			addClauseIfRequired(preparedStmtList, builder);
			builder.append(" fsm_address.locality IN (").append(createQuery(locality)).append(")");
			addToPreparedStatement(preparedStmtList, locality);

		}

		List<String> ids = criteria.getIds();
		if (!CollectionUtils.isEmpty(ids)) {
			addClauseIfRequired(preparedStmtList, builder);
			builder.append(" fsm.id IN (").append(createQuery(ids)).append(")");
			addToPreparedStatement(preparedStmtList, ids);

		}

		if (criteria.getApplicationType() != null) {
			addClauseIfRequired(preparedStmtList, builder);
			builder.append(" fsm.applicationType=? ");
			preparedStmtList.add(criteria.getApplicationType());

		}

		List<String> oldApplicationNo = criteria.getOldApplicationNos();
		if (!CollectionUtils.isEmpty(oldApplicationNo)) {
			addClauseIfRequired(preparedStmtList, builder);
			builder.append(" fsm.oldApplicationNo IN (").append(createQuery(oldApplicationNo)).append(")");
			addToPreparedStatement(preparedStmtList, oldApplicationNo);

		}

		if (criteria.getFromDate() != null && criteria.getToDate() != null) {

			Calendar fromDate = Calendar.getInstance(TimeZone.getDefault());
			fromDate.setTimeInMillis(criteria.getFromDate());
			fromDate.set(Calendar.HOUR_OF_DAY, 0);
			fromDate.set(Calendar.MINUTE, 0);
			fromDate.set(Calendar.SECOND, 0);

			Calendar toDate = Calendar.getInstance(TimeZone.getDefault());
			toDate.setTimeInMillis(criteria.getToDate());
			toDate.set(Calendar.HOUR_OF_DAY, 23);
			toDate.set(Calendar.MINUTE, 59);
			toDate.set(Calendar.SECOND, 59);
			toDate.set(Calendar.MILLISECOND, 0);

			addClauseIfRequired(preparedStmtList, builder);
			builder.append(" fsm.createdtime BETWEEN ").append(fromDate.getTimeInMillis()).append(" AND ")
					.append(toDate.getTimeInMillis());
		}

		List<String> ownerIds = criteria.getOwnerIds();
		if (!CollectionUtils.isEmpty(ownerIds)) {
			addClauseIfRequired(preparedStmtList, builder);
			builder.append(" fsm.accountId IN (").append(createQuery(ownerIds)).append(")");
			addToPreparedStatement(preparedStmtList, ownerIds);
		}

		if (org.apache.commons.lang3.StringUtils.isNotBlank(dsoId)) {
			addClauseIfRequired(preparedStmtList, builder);
			builder.append(" fsm.dso_id = ?");
			preparedStmtList.add(dsoId);
		}
		return addPaginationWrapper(builder.toString(), preparedStmtList, criteria);

	}

	/**
	 * 
	 * @param query            prepared Query
	 * @param preparedStmtList values to be replased on the query
	 * @param criteria         fsm search criteria
	 * @return the query by replacing the placeholders with preparedStmtList
	 */
	private String addPaginationWrapper(String query, List<Object> preparedStmtList, FSMSearchCriteria criteria) {

		int limit = config.getDefaultLimit();
		int offset = config.getDefaultOffset();
		String finalQuery = PAGINATION_WRAPPER.replace("{}", query);

		if (criteria.getLimit() != null && criteria.getLimit() <= config.getMaxSearchLimit())
			limit = criteria.getLimit();

		if (criteria.getLimit() != null && criteria.getLimit() > config.getMaxSearchLimit()) {
			limit = config.getMaxSearchLimit();
		}

		if (criteria.getOffset() != null)
			offset = criteria.getOffset();

		StringBuilder orderQuery = new StringBuilder();
		addOrderByClause(orderQuery, criteria);
		finalQuery = finalQuery.replace("{orderby}", orderQuery.toString());

		if (limit == -1) {
			finalQuery = finalQuery.replace("{pagination}", "");
		} else {
			finalQuery = finalQuery.replace("{pagination}", " offset ?  limit ?  ");
			preparedStmtList.add(offset);
			preparedStmtList.add(limit);
		}

		return finalQuery;

	}

	private void addClauseIfRequired(List<Object> values, StringBuilder queryString) {
		if (values.isEmpty())
			queryString.append(" WHERE ");
		else {
			queryString.append(" AND");
		}
	}

	private void addToPreparedStatement(List<Object> preparedStmtList, List<String> ids) {
		ids.forEach(id -> {
			preparedStmtList.add(id);
		});

	}

	private Object createQuery(List<String> ids) {
		StringBuilder builder = new StringBuilder();
		int length = ids.size();
		for (int i = 0; i < length; i++) {
			builder.append(" ?");
			if (i != length - 1)
				builder.append(",");
		}
		return builder.toString();
	}

	/**
	 * 
	 * @param builder
	 * @param criteria
	 */
	private void addOrderByClause(StringBuilder builder, FSMSearchCriteria criteria) {

		if (StringUtils.isEmpty(criteria.getSortBy()))
			builder.append(" ORDER BY fsm_lastmodifiedtime ");

		else if (criteria.getSortBy() == FSMSearchCriteria.SortBy.locality)
			builder.append(" ORDER BY fsm_address.locality ");

		else if (criteria.getSortBy() == FSMSearchCriteria.SortBy.applicationStatus)
			builder.append(" ORDER BY fsm.applicationStatus ");

		else if (criteria.getSortBy() == FSMSearchCriteria.SortBy.applicationNumber)
			builder.append(" ORDER BY fsm.applicationno ");

		else if (criteria.getSortBy() == FSMSearchCriteria.SortBy.propertyUsage)
			builder.append(" ORDER BY fsm.propertyUsage ");

		else if (criteria.getSortBy() == FSMSearchCriteria.SortBy.vehicle)
			builder.append(" ORDER BY fsm.vehicle_id ");

		else if (criteria.getSortBy() == FSMSearchCriteria.SortBy.createdTime)
			builder.append(" ORDER BY fsm.createdtime ");

		if (criteria.getSortOrder() == FSMSearchCriteria.SortOrder.ASC)
			builder.append(" ASC ");
		else
			builder.append(" DESC ");

	}

	public String getFSMLikeQuery(FSMSearchCriteria criteria, List<Object> preparedStmtList) {

		StringBuilder builder = new StringBuilder(QUERY);

		List<String> ids = criteria.getIds();
		if (!CollectionUtils.isEmpty(ids)) {

			addClauseIfRequired(preparedStmtList, builder);
			builder.append(" fsm.id IN (").append(createQuery(ids)).append(")");
			addToPreparedStatement(preparedStmtList, ids);
		}

		return addPaginationClause(builder, preparedStmtList, criteria);

	}

	private String addPaginationClause(StringBuilder builder, List<Object> preparedStmtList,
			FSMSearchCriteria criteria) {

		if (criteria.getLimit() != null && criteria.getLimit() != 0) {
			builder.append(
					"and fsm.id in (select id from eg_fsm_application where tenantid= ? order by id offset ? limit ?)");
			preparedStmtList.add(criteria.getTenantId());
			preparedStmtList.add(criteria.getOffset());
			preparedStmtList.add(criteria.getLimit());

			addOrderByClause(builder, criteria);

		} else {
			addOrderByClause(builder, criteria);
		}
		return builder.toString();
	}

	public String getTripDetailSarchQuery(String referenceNumber, int numOfRecords, List<Object> preparedStmtList) {
		StringBuilder builder = new StringBuilder(GET_VEHICLE_TRIPS_LIST);
		preparedStmtList.add(referenceNumber);
		if (numOfRecords != 0) {
			builder.append("fetch first ? rows only");
			preparedStmtList.add(numOfRecords);
		}
		return builder.toString();
	}

	public String getTripDetailSarchQuery(String referenceNumber, int numOfRecords, List<Object> preparedStmtList,
			Boolean waitingForDisposal) {
		StringBuilder builder = new StringBuilder(GET_WAITING_FOR_DISPOSAL_VEHICLE_TRIPS_LIST);
		preparedStmtList.add(referenceNumber);
		if (numOfRecords != 0) {
			builder.append("fetch first ? rows only");
			preparedStmtList.add(numOfRecords);
		}
		return builder.toString();
	}

	public String getFSMDashboardCountQuery() {

//		StringBuilder builder = new StringBuilder(dashboardSearchQuery);
//		return builder.toString();
		return dashboardSearchQuery;
	}

	public String getCompletedApplicationsSearchQuery(FSMSearchCriteria criteria,RequestInfo requestInfo, List<Object> preparedStmtList) {

		StringBuilder builder = new StringBuilder(completedApplicationsQuery);
		if (criteria.getTenantId() != null) {
			log.info("Tenantid "+criteria.getTenantId());
			if (criteria.getTenantId().split("\\.").length == 1) {
				addClauseIfRequired(preparedStmtList, builder);
				builder.append(" fsm.tenantid like ?");
				preparedStmtList.add('%' + criteria.getTenantId() + '%');
			} else {
				addClauseIfRequired(preparedStmtList, builder);
				builder.append(" fsm.tenantid=? ");
				preparedStmtList.add(criteria.getTenantId());
			}
		}
	
			List<String> applicationStatus = Arrays.asList(
				"CITIZEN_FEEDBACK_PENDING",
				"COMPLETED"
			);

			addClauseIfRequired(preparedStmtList, builder);
			builder.append(" fsm.applicationStatus IN (")
				.append(createQuery(applicationStatus))
				.append(")");
			addToPreparedStatement(preparedStmtList, applicationStatus);

		List<String> locality = criteria.getLocality();
		if (!CollectionUtils.isEmpty(locality)) {
			log.info("locality "+criteria.getLocality().toString());
			addClauseIfRequired(preparedStmtList, builder);
			builder.append(" fsm_address.locality IN (").append(createQuery(locality)).append(")");
			addToPreparedStatement(preparedStmtList, locality);

		}

		List<String> id = Arrays.asList(requestInfo.getUserInfo().getUuid());

		if (!id.isEmpty()) {
			log.info("User UUID "+id);
			addClauseIfRequired(preparedStmtList, builder);
			builder.append(" fsm_driver.owner_id IN (").append(createQuery(id)).append(")");
			addToPreparedStatement(preparedStmtList, id);

		}

		
		return addPaginationWrapper(builder.toString(), preparedStmtList, criteria);

	}

	
}

