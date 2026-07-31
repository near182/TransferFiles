package axa;
import org.apache.log4j.Level
import org.apache.log4j.Logger
import groovy.json.JsonSlurperClassic

log = Logger.getLogger("com.axa.jobs.iam.update")
log.setLevel(Level.DEBUG)
log.info "Start Job IAM Update"
def script_root = "E:\\Program Files\\Atlassian\\Application Data\\JIRA\\scripts"

File sourceFile = new File("${script_root}\\General\\AXA.Util.groovy");
Class groovyClass = new GroovyClassLoader(getClass().getClassLoader()).parseClass(sourceFile);
GroovyObject axaUtil = (GroovyObject) groovyClass.newInstance();

def environment = axaUtil.getEnvironment();

sourceFile = new File("${script_root}\\General\\AXA.IAM.groovy");
groovyClass = new GroovyClassLoader(getClass().getClassLoader()).parseClass(sourceFile);
GroovyObject iam = (GroovyObject) groovyClass.newInstance(); 

iam.updateFiles();

log.info "Update System - IAM"
def jsonApp = new File("IAM\\Applications.json").getText('UTF-8');
def dataApp = new JsonSlurperClassic().parseText(jsonApp);

log.info "Update Role - IAM"
def jsonRoles = new File("IAM\\Roles.json").getText('UTF-8');
def dataRoles = new JsonSlurperClassic().parseText(jsonRoles);

def excludedApps = [
    "Active Directory", "Acsel-e ITT", "Acsel-e PP", "Acsel-e UAT",
    "Automate - HML", "CIT - HML", "CITNET - HML",
    "EasyWay IRPJ - HML", "EasyWay PIS COFINS - HML", "EasyWay Tributos - HML",
    "eSolution - DEV", "eSolution - HML", "Genesis - HML",
    "GTI - ITT", "GTI - PP", "GTI - UAT",
    "ITG - DEV", "ITG - HML", "ITG - ITT",
    "MCA - HML", "OniBusiness - DEV", "OniBusiness - HML",
    "SAF - HML"
];

def apps = dataApp.Resources.findAll { 
    !it.name.contains("RH -") && !excludedApps.contains(it.name) 
    }.collect {it.name};
def roles = dataRoles.Resources.findAll { it.type.name == "business" && it.att_pasta == false && it.att_dados == false && it.att_sys == true}.collect {it.name}

apps.addAll(roles)
axaUtil.updateOptions("System - IAM", apps);

log.info "Update Network Folder - IAM"
axaUtil.updateOptions("Network Folder - IAM", dataRoles.Resources.findAll { it.type.name == "business" && it.att_pasta == true }.collect {it.name} );

log.info "Update Data Access - IAM"
axaUtil.updateOptions("Data Access - IAM", dataRoles.Resources.findAll { it.type.name == "business" && it.att_dados == true }.collect {it.name} );

log.info "Update Entitlements - IAM"
def jsonEnt = new File("IAM\\Entitlements.json").getText('UTF-8');
def dataEnt = new JsonSlurperClassic().parseText(jsonEnt);
axaUtil.updateOptions("Entitlements - IAM",dataEnt.Resources.findAll { it.requestable == true}.collect {it.displayableName});

log.info "Finish Job IAM Update"