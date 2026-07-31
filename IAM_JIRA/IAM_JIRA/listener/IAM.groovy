package axa;
import com.atlassian.jira.component.ComponentAccessor
import com.atlassian.jira.issue.MutableIssue
import org.apache.log4j.Logger
import org.apache.log4j.Level
import groovy.json.*

def log = Logger.getLogger("com.axa.listeners.iam")
log.setLevel(Level.DEBUG)
log.info "Start Listener IAM \u00E7" 

def script_root = "E:\\Program Files\\Atlassian\\Application Data\\JIRA\\scripts"

File sourceFile = new File("${script_root}\\General\\AXA.Util.groovy");
Class groovyClass = new GroovyClassLoader(getClass().getClassLoader()).parseClass(sourceFile);
GroovyObject axaUtil = (GroovyObject) groovyClass.newInstance();

def environment = axaUtil.getEnvironment();

sourceFile = new File("${script_root}\\General\\AXA.IAM.groovy");
groovyClass = new GroovyClassLoader(getClass().getClassLoader()).parseClass(sourceFile);
GroovyObject axaIAM = (GroovyObject) groovyClass.newInstance();

def customFieldManager = ComponentAccessor.getCustomFieldManager();
def cf = customFieldManager.getCustomFieldObjectByName("Customer Request Type");
def requestType = event.issue.getCustomFieldValue(cf)

def evt = event.getEventTypeId();
def acceptedRequest = [];

acceptedRequest << "sd/8c415adb-c3c5-41d2-982d-6ae4dca1237d" //Acesso a Grupo - 0
acceptedRequest << "sd/d8c56fa6-cf91-4e2f-95da-e97eb3331058" //Acesso a Sistema - 1
acceptedRequest << "sd/956b65fd-a46a-47d9-afb2-02ad5e872f1d" //Acesso a Pasta de Rede - 2
acceptedRequest << "sd/af3df392-bc27-4ecb-9610-aa3c869dba57" //Acesso a Dados - 3

acceptedRequest << "iamsd/8ee79969-2967-409c-b1f0-47aed9896ea6" //Acesso a Pasta de Rede - 4
acceptedRequest << "iamsd/8b0f8652-297f-4165-b06e-f3b83ab169e5" //Acesso a Sistema - 5
acceptedRequest << "iamsd/579363b2-d51f-413e-98c2-9958f669d2e0" //Acesso a Dados - 6

acceptedRequest << "sd/ebe4d582-fb84-45d9-b994-ca2f5dd437c3" //Softwares Controlados - 7
acceptedRequest << "iamsd/ddd9b049-6236-4c91-93ca-90def24dc67e" //Softwares Controlados - 8

acceptedRequest << "sd/16a2526b-21e2-4115-91ac-09ee01605047" //Acesso a Banco de Dados - 9
acceptedRequest << "iamsd/d211639d-9402-4af7-bfad-f4589a1b40dd" //Acesso a Banco de Dados - 10



log.info "Request Type ${requestType.toString()}"

if(!acceptedRequest.contains(requestType.toString())) return;

if(requestType.toString() == acceptedRequest[1] || requestType.toString() == acceptedRequest[5]) //Acesso a Sistema
{
    log.info "Request Type: Acesso a Sistema"

    log.info "Read Entitlement Field"
    def cfEntitlement = customFieldManager.getCustomFieldObjectByName("Entitlements - IAM");
    def entitlementValue = event.issue.getCustomFieldValue(cfEntitlement) as String;
    log.info "Entitlement: ${entitlementValue}"

    log.info "Read Application Field"
    def cfApplication = customFieldManager.getCustomFieldObjectByName("System - IAM");
    def applicationValue = event.issue.getCustomFieldValue(cfApplication) as String;
    log.info "Application: ${applicationValue}"

    def jsonApp = new File("IAM\\Applications.json").getText('UTF-8');
    def dataApp = new JsonSlurperClassic().parseText(jsonApp);
    def jsonEnt = new File("IAM\\Entitlements.json").getText('UTF-8');
    def dataEnt = new JsonSlurperClassic().parseText(jsonEnt);
    def jsonRoles = new File("IAM\\Roles.json").getText('UTF-8');
    def dataRoles = new JsonSlurperClassic().parseText(jsonRoles);

    if(dataApp.Resources == null || dataEnt.Resources == null) return;
    
    def application = dataApp.Resources.find { it.name == applicationValue};
    def entitlements = null;

    if(entitlementValue != null && application != null){
        entitlements = dataEnt.Resources.findAll { it.application.value == application.id && entitlementValue.contains(it.displayableName)};
    }
      
    def jsonRequest = null;
    def dataRequest = null

    if(application == null){
        application = dataRoles.Resources.find { it.name == applicationValue};

        jsonRequest = new File("IAM\\RequestRole.json").getText("UTF-8");
        dataRequest = new JsonSlurperClassic().parseText(jsonRequest);

        dataRequest["urn:ietf:params:scim:schemas:sailpoint:1.0:LaunchedWorkflow"].input = [];
        def objApp = new JsonSlurperClassic().parseText("{ \"key\":\"idAplicação\", \"value\":\"IIQ\" }");
        dataRequest["urn:ietf:params:scim:schemas:sailpoint:1.0:LaunchedWorkflow"].input << objApp;
        def objAccess = new JsonSlurperClassic().parseText("{ \"key\":\"idAcessos\", \"value\":\"${application.id}\" }");
        dataRequest["urn:ietf:params:scim:schemas:sailpoint:1.0:LaunchedWorkflow"].input << objAccess;
        def objLogin = new JsonSlurperClassic().parseText("{ \"key\":\"loginDeRede\", \"value\":\"${issue.getReporterUser().username}\" }");
        dataRequest["urn:ietf:params:scim:schemas:sailpoint:1.0:LaunchedWorkflow"].input << objLogin;    
        def objFlow = new JsonSlurperClassic().parseText("{ \"key\":\"flow\", \"value\":\"Solicitação via Jira\" }");
        dataRequest["urn:ietf:params:scim:schemas:sailpoint:1.0:LaunchedWorkflow"].input << objFlow;
        def objJIRA = new JsonSlurperClassic().parseText("{ \"key\":\"issueID\", \"value\":\"${issue.key}\" }");
        dataRequest["urn:ietf:params:scim:schemas:sailpoint:1.0:LaunchedWorkflow"].input << objJIRA;
    }
    else
    {
        jsonRequest = new File("IAM\\RequestSystem.json").getText("UTF-8");
        dataRequest = new JsonSlurperClassic().parseText(jsonRequest);
        dataRequest["urn:ietf:params:scim:schemas:sailpoint:1.0:LaunchedWorkflow"].input = [];

        def objApp = new JsonSlurperClassic().parseText("{ \"key\":\"idAplicação\", \"value\":\"${application.id}\" }");
        dataRequest["urn:ietf:params:scim:schemas:sailpoint:1.0:LaunchedWorkflow"].input << objApp;    

        if(entitlements != null){
            def objAccess = new JsonSlurperClassic().parseText("{ \"key\":\"idAcessos\", \"value\":\"${entitlements.collect { it.id }.join(",") }\" }");
            dataRequest["urn:ietf:params:scim:schemas:sailpoint:1.0:LaunchedWorkflow"].input << objAccess;
        }    

        def objLogin = new JsonSlurperClassic().parseText("{ \"key\":\"loginDeRede\", \"value\":\"${issue.getReporterUser().username}\" }");
        dataRequest["urn:ietf:params:scim:schemas:sailpoint:1.0:LaunchedWorkflow"].input << objLogin;  

        def objFlow = new JsonSlurperClassic().parseText("{ \"key\":\"flow\", \"value\":\"Solicitação via Jira\" }");
        dataRequest["urn:ietf:params:scim:schemas:sailpoint:1.0:LaunchedWorkflow"].input << objFlow;
        
        def objJIRA = new JsonSlurperClassic().parseText("{ \"key\":\"issueID\", \"value\":\"${issue.key}\" }");
        dataRequest["urn:ietf:params:scim:schemas:sailpoint:1.0:LaunchedWorkflow"].input << objJIRA;
    }
    
    log.info "Write new file"
    def out = StringEscapeUtils.unescapeJavaScript(JsonOutput.toJson(dataRequest))
    File file = new File("IAM\\_History\\${event.issue.key}-request.json")
    file.write out
    
}
else if(requestType.toString() == acceptedRequest[0]) //Acesso a Grupo
{
    log.info "Request Type: Acesso a Grupo"
    log.info "Read Role Field"
    def cfRole = customFieldManager.getCustomFieldObjectByName("Role - IAM");    
    def roleValue = event.issue.getCustomFieldValue(cfRole) as String;
    log.info "Role: ${roleValue}"

    def jsonRoles = new File("IAM\\Roles.json").getText('UTF-8');
    def dataRoles = new JsonSlurperClassic().parseText(jsonRoles);
    
    if(dataRoles.Resources == null) return;
    
    def role = dataRoles.Resources.find { it.name == roleValue }
    def jsonRequest = new File("IAM\\RequestRole.json").getText("UTF-8");
       def dataRequest = new JsonSlurperClassic().parseText(jsonRequest);

    dataRequest["urn:ietf:params:scim:schemas:sailpoint:1.0:LaunchedWorkflow"].input = [];
    def objApp = new JsonSlurperClassic().parseText("{ \"key\":\"idAplicação\", \"value\":\"IIQ\" }");
    dataRequest["urn:ietf:params:scim:schemas:sailpoint:1.0:LaunchedWorkflow"].input << objApp;
    def objAccess = new JsonSlurperClassic().parseText("{ \"key\":\"idAcessos\", \"value\":\"${role.id}\" }");
    dataRequest["urn:ietf:params:scim:schemas:sailpoint:1.0:LaunchedWorkflow"].input << objAccess;
    def objLogin = new JsonSlurperClassic().parseText("{ \"key\":\"loginDeRede\", \"value\":\"${issue.getReporterUser().username}\" }");
    dataRequest["urn:ietf:params:scim:schemas:sailpoint:1.0:LaunchedWorkflow"].input << objLogin;    
    def objFlow = new JsonSlurperClassic().parseText("{ \"key\":\"flow\", \"value\":\"Solicitação via Jira\" }");
    dataRequest["urn:ietf:params:scim:schemas:sailpoint:1.0:LaunchedWorkflow"].input << objFlow;
    def objJIRA = new JsonSlurperClassic().parseText("{ \"key\":\"issueID\", \"value\":\"${issue.key}\" }");
    dataRequest["urn:ietf:params:scim:schemas:sailpoint:1.0:LaunchedWorkflow"].input << objJIRA;
    
    log.info "Write new file"
    def out = StringEscapeUtils.unescapeJavaScript(JsonOutput.toJson(dataRequest))
    File file = new File("IAM\\_History\\${event.issue.key}-request.json")
    file.write out
}
else if(requestType.toString() == acceptedRequest[2] || requestType.toString() == acceptedRequest[4]) //Pasta de Rede
{
    log.info "Request Type: Acesso a Pasta de Rede"
    log.info "Read Role Field"
    def cfRole = customFieldManager.getCustomFieldObjectByName("Network Folder - IAM");    
    def roleValue = event.issue.getCustomFieldValue(cfRole) as String;
    log.info "Role: ${roleValue}"

    def jsonRoles = new File("IAM\\Roles.json").getText('UTF-8');
    def dataRoles = new JsonSlurperClassic().parseText(jsonRoles);
    
    if(dataRoles.Resources == null) return;
    
    def role = dataRoles.Resources.find { it.name == roleValue }
    def jsonRequest = new File("IAM\\RequestRole.json").getText("UTF-8");
       def dataRequest = new JsonSlurperClassic().parseText(jsonRequest);

    dataRequest["urn:ietf:params:scim:schemas:sailpoint:1.0:LaunchedWorkflow"].input = [];
    def objApp = new JsonSlurperClassic().parseText("{ \"key\":\"idAplicação\", \"value\":\"IIQ\" }");
    dataRequest["urn:ietf:params:scim:schemas:sailpoint:1.0:LaunchedWorkflow"].input << objApp;
    def objAccess = new JsonSlurperClassic().parseText("{ \"key\":\"idAcessos\", \"value\":\"${role.id}\" }");
    dataRequest["urn:ietf:params:scim:schemas:sailpoint:1.0:LaunchedWorkflow"].input << objAccess;
    def objLogin = new JsonSlurperClassic().parseText("{ \"key\":\"loginDeRede\", \"value\":\"${issue.getReporterUser().username}\" }");
    dataRequest["urn:ietf:params:scim:schemas:sailpoint:1.0:LaunchedWorkflow"].input << objLogin;    
    def objFlow = new JsonSlurperClassic().parseText("{ \"key\":\"flow\", \"value\":\"Solicitação via Jira\" }");
    dataRequest["urn:ietf:params:scim:schemas:sailpoint:1.0:LaunchedWorkflow"].input << objFlow;
    def objJIRA = new JsonSlurperClassic().parseText("{ \"key\":\"issueID\", \"value\":\"${issue.key}\" }");
    dataRequest["urn:ietf:params:scim:schemas:sailpoint:1.0:LaunchedWorkflow"].input << objJIRA;
    
    log.info "Write new file"
    def out = StringEscapeUtils.unescapeJavaScript(JsonOutput.toJson(dataRequest))
    File file = new File("IAM\\_History\\${event.issue.key}-request.json")
    file.write out
}
else if(requestType.toString() == acceptedRequest[3] || requestType.toString() == acceptedRequest[6]) //Acesso a Dados
{
    log.info "Request Type: Acesso a Dados"
    log.info "Read Role Field"
    def cfRole = customFieldManager.getCustomFieldObjectByName("Data Access - IAM");    
    def roleValue = event.issue.getCustomFieldValue(cfRole) as String;
    log.info "Role: ${roleValue}"

    def jsonRoles = new File("IAM\\Roles.json").getText('UTF-8');
    def dataRoles = new JsonSlurperClassic().parseText(jsonRoles);
    
    if(dataRoles.Resources == null) return;
    
    def role = dataRoles.Resources.find { it.name == roleValue }
    def jsonRequest = new File("IAM\\RequestRole.json").getText("UTF-8");
       def dataRequest = new JsonSlurperClassic().parseText(jsonRequest);

    dataRequest["urn:ietf:params:scim:schemas:sailpoint:1.0:LaunchedWorkflow"].input = [];
    def objApp = new JsonSlurperClassic().parseText("{ \"key\":\"idAplicação\", \"value\":\"IIQ\" }");
    dataRequest["urn:ietf:params:scim:schemas:sailpoint:1.0:LaunchedWorkflow"].input << objApp;
    def objAccess = new JsonSlurperClassic().parseText("{ \"key\":\"idAcessos\", \"value\":\"${role.id}\" }");
    dataRequest["urn:ietf:params:scim:schemas:sailpoint:1.0:LaunchedWorkflow"].input << objAccess;
    def objLogin = new JsonSlurperClassic().parseText("{ \"key\":\"loginDeRede\", \"value\":\"${issue.getReporterUser().username}\" }");
    dataRequest["urn:ietf:params:scim:schemas:sailpoint:1.0:LaunchedWorkflow"].input << objLogin;    
    def objFlow = new JsonSlurperClassic().parseText("{ \"key\":\"flow\", \"value\":\"Solicitação via Jira\" }");
    dataRequest["urn:ietf:params:scim:schemas:sailpoint:1.0:LaunchedWorkflow"].input << objFlow;
    def objJIRA = new JsonSlurperClassic().parseText("{ \"key\":\"issueID\", \"value\":\"${issue.key}\" }");
    dataRequest["urn:ietf:params:scim:schemas:sailpoint:1.0:LaunchedWorkflow"].input << objJIRA;
    
    log.info "Write new file"
    def out = StringEscapeUtils.unescapeJavaScript(JsonOutput.toJson(dataRequest))
    File file = new File("IAM\\_History\\${event.issue.key}-request.json")
    file.write out
}
else if(requestType.toString() == acceptedRequest[7] || requestType.toString() == acceptedRequest[8]) //Softwares Controlados
{
    log.info "Request Type: Softwares Controlados"
    log.info "Read Role Field"
    def cfRole = customFieldManager.getCustomFieldObjectByName("Controlled Software - IAM");    
    def roleValue = event.issue.getCustomFieldValue(cfRole) as String;
    log.info "Role: ${roleValue}"

    def jsonRoles = new File("IAM\\Roles.json").getText('UTF-8');
    def dataRoles = new JsonSlurperClassic().parseText(jsonRoles);
    
    if(dataRoles.Resources == null) return;
    
    def role = dataRoles.Resources.find { it.name == roleValue }
    def jsonRequest = new File("IAM\\RequestRole.json").getText("UTF-8");
       def dataRequest = new JsonSlurperClassic().parseText(jsonRequest);

    dataRequest["urn:ietf:params:scim:schemas:sailpoint:1.0:LaunchedWorkflow"].input = [];
    def objApp = new JsonSlurperClassic().parseText("{ \"key\":\"idAplicação\", \"value\":\"IIQ\" }");
    dataRequest["urn:ietf:params:scim:schemas:sailpoint:1.0:LaunchedWorkflow"].input << objApp;
    def objAccess = new JsonSlurperClassic().parseText("{ \"key\":\"idAcessos\", \"value\":\"${role.id}\" }");
    dataRequest["urn:ietf:params:scim:schemas:sailpoint:1.0:LaunchedWorkflow"].input << objAccess;
    def objLogin = new JsonSlurperClassic().parseText("{ \"key\":\"loginDeRede\", \"value\":\"${issue.getReporterUser().username}\" }");
    dataRequest["urn:ietf:params:scim:schemas:sailpoint:1.0:LaunchedWorkflow"].input << objLogin;    
    def objFlow = new JsonSlurperClassic().parseText("{ \"key\":\"flow\", \"value\":\"Solicitação via Jira\" }");
    dataRequest["urn:ietf:params:scim:schemas:sailpoint:1.0:LaunchedWorkflow"].input << objFlow;
    def objJIRA = new JsonSlurperClassic().parseText("{ \"key\":\"issueID\", \"value\":\"${issue.key}\" }");
    dataRequest["urn:ietf:params:scim:schemas:sailpoint:1.0:LaunchedWorkflow"].input << objJIRA;
    
    log.info "Write new file"
    def out = StringEscapeUtils.unescapeJavaScript(JsonOutput.toJson(dataRequest))
    File file = new File("IAM\\_History\\${event.issue.key}-request.json")
    file.write out
}
else if(requestType.toString() == acceptedRequest[9] || requestType.toString() == acceptedRequest[10]) //Acesso a Banco de Dados
{
    log.info "Request Type: Acesso a Banco de Dados"
    log.info "Read Role Field"
    def cfRole = customFieldManager.getCustomFieldObjectByName("Data Base - IAM");    
    def texto = event.issue.getCustomFieldValue(cfRole) as String;
    
    // Dividir a string com base no caractere ":"
    def partes = texto.split(':');

    // Acessar o valor a partir do segundo ":" (índice 2)
    def valor = partes[2];
    def roleValue = valor[0..-2];
    log.info "Role: ${roleValue}"

    def jsonRoles = new File("IAM\\Roles.json").getText('UTF-8');
    def dataRoles = new JsonSlurperClassic().parseText(jsonRoles);
    
    if(dataRoles.Resources == null) return;
    
    def role = dataRoles.Resources.find { it.name == roleValue }
    def jsonRequest = new File("IAM\\RequestRole.json").getText("UTF-8");
       def dataRequest = new JsonSlurperClassic().parseText(jsonRequest);

    dataRequest["urn:ietf:params:scim:schemas:sailpoint:1.0:LaunchedWorkflow"].input = [];
    def objApp = new JsonSlurperClassic().parseText("{ \"key\":\"idAplicação\", \"value\":\"IIQ\" }");
    dataRequest["urn:ietf:params:scim:schemas:sailpoint:1.0:LaunchedWorkflow"].input << objApp;
    def objAccess = new JsonSlurperClassic().parseText("{ \"key\":\"idAcessos\", \"value\":\"${role.id}\" }");
    dataRequest["urn:ietf:params:scim:schemas:sailpoint:1.0:LaunchedWorkflow"].input << objAccess;
    def objLogin = new JsonSlurperClassic().parseText("{ \"key\":\"loginDeRede\", \"value\":\"${issue.getReporterUser().username}\" }");
    dataRequest["urn:ietf:params:scim:schemas:sailpoint:1.0:LaunchedWorkflow"].input << objLogin;    
    def objFlow = new JsonSlurperClassic().parseText("{ \"key\":\"flow\", \"value\":\"Solicitação via Jira\" }");
    dataRequest["urn:ietf:params:scim:schemas:sailpoint:1.0:LaunchedWorkflow"].input << objFlow;
    def objJIRA = new JsonSlurperClassic().parseText("{ \"key\":\"issueID\", \"value\":\"${issue.key}\" }");
    dataRequest["urn:ietf:params:scim:schemas:sailpoint:1.0:LaunchedWorkflow"].input << objJIRA;
    
    log.info "Write new file"
    def out = StringEscapeUtils.unescapeJavaScript(JsonOutput.toJson(dataRequest))
    File file = new File("IAM\\_History\\${event.issue.key}-request.json")
    file.write out
}

log.info "Send Request to IAM ${event.issue.key}"
axaIAM.sendRequest(event.issue.key);    
log.info "Finish Listener IAM"