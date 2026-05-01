import com.thoughtworks.gauge.Step;

public class TimeoutExampleSteps {

    @Step("Print timeout environment variables")
    public void printTimeoutEnvVars() {
        String connTimeout = System.getenv("runner_connection_timeout");
        String reqTimeout = System.getenv("runner_request_timeout");

        System.out.println("=== TIMEOUT ENV VARS (as seen by Java runner) ===");
        System.out.println("runner_connection_timeout = " + connTimeout);
        System.out.println("runner_request_timeout    = " + reqTimeout);
        System.out.println("=================================================");
    }
}
