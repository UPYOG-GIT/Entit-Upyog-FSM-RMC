import React from "react";
import { Header, Loader, Card } from "@upyog/digit-ui-react-components";
import MyApplication from "./MyApplication";
import { useTranslation } from "react-i18next";
import { FSMService } from "../../../../../../libraries/src/services/elements/FSM";

export const MyApplications = () => {
  const { t } = useTranslation();
  // const tenantId = Digit.ULBService.getCurrentTenantId();
  const { info: userInfo } = Digit.UserService.getUser();
  // console.log("Digit.ULBService "+JSON.stringify(Digit.ULBService))
  const tenantId = Digit.ULBService.getCitizenCurrentTenant();
  const isDriver = userInfo?.roles?.some((role) => role.code === "FSM_DRIVER");
  const [driverApplications, setDriverApplications] = React.useState([]);
  const [isDriverLoading, setIsDriverLoading] = React.useState(isDriver);
  // const tenantId = userInfo?.tenantId;
  // console.log("userInfo " + JSON.stringify(userInfo))

  React.useEffect(() => {
    if (!isDriver) {
      setIsDriverLoading(false);
      return;
    }

    let isMounted = true;
    const getCompletedApplications = async () => {
      try {
        const response = await FSMService.searchCompletedApplications(tenantId,
          userInfo.uuid,
          100,
        );
        if (isMounted) {
          setDriverApplications(response.fsm || []);
        }
      } catch (error) {
        console.error(error);
      } finally {
        if (isMounted) {
          setIsDriverLoading(false);
        }
      }
    };

    setIsDriverLoading(true);
    getCompletedApplications();
    return () => {
      isMounted = false;
    };
  }, [isDriver, tenantId, userInfo.uuid]);

  const {
    isLoading: isSearchLoading,
    data: { data: { table: applications = [] } = {} } = {},
  } = Digit.Hooks.fsm.useSearchAll(
    tenantId,
    {
      uuid: userInfo.uuid,
      limit: 100,
    },
    null,
    { enabled: !isDriver }
  );
  const applicationsList = isDriver ? driverApplications : applications;
  const isLoading = isDriver ? isDriverLoading : isSearchLoading;

  if (isLoading) {
    return <Loader />;
  }

  return (
    <React.Fragment>
      <div>
        <Header>{t("CS_FSM_APPLICATION_TITLE_MY_APPLICATION")}</Header>
        {applicationsList?.length > 0 &&
          applicationsList.map((application, index) => (
            <div key={index}>
              <MyApplication application={application} />
            </div>
          ))}
        {applicationsList.length === 0 && (
          <Card>
            <p style={{ textAlign: "center" }}>{`${t("FSM_NO_APPLICATION")} ${userInfo.mobileNumber}`}</p>
          </Card>
        )}
      </div>
    </React.Fragment>
  );
};
