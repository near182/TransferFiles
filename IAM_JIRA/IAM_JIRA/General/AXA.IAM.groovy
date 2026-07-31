package axa;
import org.apache.log4j.Level
import org.apache.log4j.Logger
import groovy.json.JsonSlurperClassic
import com.atlassian.jira.component.ComponentAccessor


public class IAM {

    Logger log;
    
    String iamUrl, token, environment;
    Long user_id;
 
    IAM(){
        environment = ComponentAccessor.getApplicationProperties().getString("jira.title");
        log = Logger.getLogger("com.axa.general.iam")
        log.setLevel(Level.DEBUG)
        user_id = ComponentAccessor.getJiraAuthenticationContext().getLoggedInUser().id;
        File directory = new File("IAM");
        if (!directory.exists()) directory.mkdir();
        directory = new File("IAM\\_History");
        if (!directory.exists()) directory.mkdir();
        
        log.info "Ambiente: ${environment}";

        if(environment == "JIRA PRD") iamUrl = "http://pragiiambtsp01:8080";
        else if(environment == "JIRA HML") iamUrl = "https://iamdev";
        
        log.info "URL IAM: ${iamUrl}";

        login();
    }

    private login(){
        log.info "Realizando Login no IAM";
        def comando = "curl-7.70.0\\bin\\curl.exe ";
        if(environment == "JIRA PRD") {
            comando += "--user h5420QbYFamTxlYnY1zrnxYxHmnXKm3U:lIqEuzOrfzeYizXH ";
        } else if(environment == "JIRA HML") {
            comando += "--user wUoktB4eYzBMZrdh9ChWrCFhKio2q9lP:0iunyFzL8vbwSYaQ ";
        }
        
        comando += "-d grant_type=client_credentials ";
        comando += "-X POST -k ";
        comando += "-oIAM\\Token.json ";
        comando += "${iamUrl}/oauth2/token";
        def result = comando.execute().waitFor();
        log.info "Resultado: ${result}";

        log.info "Resgatando Token gerado";
        def json = new File("IAM\\Token.json").getText('UTF-8');
		def data = new JsonSlurperClassic().parseText(json);
        token = data.access_token;
        log.info "Token gerado: ${token}";
    }
    public sendRequest(issueKey){
        log.info "Send Request ${issueKey}";
        def comando = "curl-7.70.0\\bin\\curl.exe ";
        comando += "-H \"Authorization: Bearer ${token}\" ";
        comando += "-X POST -i -v -k ";
        comando += "--data @IAM\\_History\\${issueKey}-request.json ";
        comando += "-oIAM\\_History\\${issueKey}-response.json ";
        comando += "${iamUrl}/scim/v2/LaunchedWorkflows";
        def result = comando.execute().waitFor();
        log.info "Comando(sendRequest): ${comando}"
        log.info "Resultado: ${result}";
        // def json = new File("IAM\\Applications.json").getText('UTF-8');
		// def data = new JsonSlurperClassic().parseText(json);
        // return data.Resources;
    }
    public updateFiles(){
        log.info "Update Files";
        getApplications();
        getEntitlements();
        getRoles();
    }
    private getApplications(){
        log.info "Get Applications";
        def comando = "curl-7.70.0\\bin\\curl.exe ";
        comando += "-H \"Authorization: Bearer ${token}\" ";
        comando += "-X GET -k ";
        comando += "-oIAM\\Applications.json ";
        comando += "${iamUrl}/scim/v2/Applications";
        def result = comando.execute().waitFor();
        log.info "Comando(getApplication): ${comando}"
        log.info "Resultado: ${result}";
        // def json = new File("IAM\\Applications.json").getText('UTF-8');
		// def data = new JsonSlurperClassic().parseText(json);
        // return data.Resources;
    }
    private getAccounts(){
        log.info "Get Accounts";
        def comando = "curl-7.70.0\\bin\\curl.exe ";
        comando += "-H \"Authorization: Bearer ${token}\" ";
        comando += "-X GET -k ";
        comando += "-oIAM\\Accounts.json ";
        comando += "${iamUrl}/scim/v2/Accounts";
        def result = comando.execute().waitFor();
        log.info "Resultado: ${result}";
        // def json = new File("IAM\\Accounts.json").getText('UTF-8');
		// def data = new JsonSlurperClassic().parseText(json);
        // return data.Resources;
    }
    private getUsers(){
        log.info "Get Users"
        def comando = "curl-7.70.0\\bin\\curl.exe ";
        comando += "-H \"Authorization: Bearer ${token}\" ";
        comando += "-X GET -k ";
        comando += "-oIAM\\Users.json ";
        comando += "${iamUrl}/scim/v2/Users";
        def result = comando.execute().waitFor();
        log.info "Resultado: ${result}";
        // def json = new File("IAM\\Users.json").getText('UTF-8');
		// def data = new JsonSlurperClassic().parseText(json);
        // return data.Resources;
    }
    private getEntitlements(){
        log.info "Get Entitlements"
        def comando = "curl-7.70.0\\bin\\curl.exe ";
        comando += "-H \"Authorization: Bearer ${token}\" ";
        comando += "-X GET -k ";
        comando += "-oIAM\\Entitlements.json ";
        comando += "${iamUrl}/scim/v2/Entitlements";
        def result = comando.execute().waitFor();
        log.info "Resultado: ${result}";
        // def json = new File("IAM\\Entitlements.json").getText('UTF-8');
		// def data = new JsonSlurperClassic().parseText(json);
        // return data.Resources;
    }
    private getRoles(){
        log.info "Get Roles"
        def comando = "curl-7.70.0\\bin\\curl.exe ";
        comando += "-H \"Authorization: Bearer ${token}\" ";
        comando += "-X GET -k ";
        comando += "-oIAM\\Roles.json ";
        comando += "${iamUrl}/scim/v2/Roles";
        def result = comando.execute().waitFor();
        log.info "Resultado: ${result}";
        // def json = new File("IAM\\Roles.json").getText('UTF-8');
		// def data = new JsonSlurperClassic().parseText(json);
        // return data.Resources;
    }
    private getPolicyViolations(){
        log.info "Get Policy Violations"
        def comando = "curl-7.70.0\\bin\\curl.exe ";
        comando += "-H \"Authorization: Bearer ${token}\" ";
        comando += "-X GET -k ";
        comando += "-oIAM\\PolicyViolations.json ";
        comando += "${iamUrl}/scim/v2/PolicyViolations";
        def result = comando.execute().waitFor();
        log.info "Resultado: ${result}";
        // def json = new File("IAM\\PolicyViolations.json").getText('UTF-8');
		// def data = new JsonSlurperClassic().parseText(json);
        // return data.Resources;
    }
    private getWorkflows(){
        log.info "Get Workflows"
        def comando = "curl-7.70.0\\bin\\curl.exe ";
        comando += "-H \"Authorization: Bearer ${token}\" ";
        comando += "-X GET -k ";
        comando += "-oIAM\\Workflows.json ";
        comando += "${iamUrl}/scim/v2/Workflows";
        def result = comando.execute().waitFor();
        log.info "Resultado: ${result}";
        // def json = new File("IAM\\Workflows.json").getText('UTF-8');
		// def data = new JsonSlurperClassic().parseText(json);
        // return data.Resources;
    }
    private getLaunchedWorkflows(){
        log.info "Get Launched Workflows"
        def comando = "curl-7.70.0\\bin\\curl.exe ";
        comando += "-H \"Authorization: Bearer ${token}\" ";
        comando += "-X GET -k ";
        comando += "-oIAM\\LaunchedWorkflows.json ";
        comando += "${iamUrl}/scim/v2/LaunchedWorkflows";
        def result = comando.execute().waitFor();
        log.info "Resultado: ${result}";
        // def json = new File("IAM\\LaunchedWorkflows.json").getText('UTF-8');
		// def data = new JsonSlurperClassic().parseText(json);
        // return data.Resources;
    }
    private getTaskResults(){
        log.info "Get Task Results"
        def comando = "curl-7.70.0\\bin\\curl.exe ";
        comando += "-H \"Authorization: Bearer ${token}\" ";
        comando += "-X GET -k ";
        comando += "-oIAM\\TaskResults.json ";
        comando += "${iamUrl}/scim/v2/TaskResults";
        def result = comando.execute().waitFor();
        log.info "Resultado: ${result}";
        // def json = new File("IAM\\TaskResults.json").getText('UTF-8');
		// def data = new JsonSlurperClassic().parseText(json);
        // return data.Resources;
    }
}

/*
======================================> usage of script <======================================
def script_root = "E:\\Program Files\\Atlassian\\Application Data\\JIRA\\scripts"
File sourceFile = new File("${script_root}\\General\\AXA.IAM.groovy");
Class groovyClass = new GroovyClassLoader(getClass().getClassLoader()).parseClass(sourceFile);
GroovyObject axaUtil = (GroovyObject) groovyClass.newInstance(url);
*/