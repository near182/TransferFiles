import com.atlassian.jira.component.ComponentAccessor
import groovy.json.JsonSlurperClassic
import org.apache.log4j.Level
import org.apache.log4j.Logger

def logger = Logger.getLogger("com.axa.behaviours.sdsd.category")
logger.setLevel(Level.DEBUG)

def singleSelect = getFieldById(getFieldChanged());
def selected_system = singleSelect.getValue();
def jsonApp = new File("IAM\\Applications.json").getText('UTF-8');
def dataApp = new JsonSlurperClassic().parseText(jsonApp);
def jsonEnt = new File("IAM\\Entitlements.json").getText('UTF-8');
def dataEnt = new JsonSlurperClassic().parseText(jsonEnt);
def jsonRoles = new File("IAM\\Roles.json").getText('UTF-8')
def dataRoles = new JsonSlurperClassic().parseText(jsonRoles)

def app = dataApp.Resources.find { it.name == selected_system}
if(app != null){
    def ents = dataEnt.Resources.findAll { it.application.value == app.id && it.requestable == true }.collect { it.displayableName }
    def optionsManager = ComponentAccessor.getOptionsManager()
    def cf = getFieldByName("Entitlements - IAM")
    def cfField = customFieldManager.getCustomFieldObject(cf.getFieldId())
    def cfConfig = cfField.getRelevantConfig(getIssueContext())
    def cfOptions = optionsManager.getOptions(cfConfig)
    def cfA = cfOptions.findAll { it.value in ents }.collectEntries { [ (it.optionId.toString()) : it.value ] }
    cf.setRequired(true);
    cf.setHidden(false);
    cf.setFieldOptions(cfA);
    cf.setFormValue(null);

    
    def description = app.descriptions?.find { it.value }?.value
    if (description) {
        def cfDesc = getFieldByName("System - IAM")
        cfDesc.setDescription(description)
        cfDesc.setHidden(false)
    } else {
        def cfDesc = getFieldByName("System - IAM")
        cfDesc.setDescription("")
    }
}else{
    def cf = getFieldByName("Entitlements - IAM")
    cf.setRequired(false);
    cf.setHidden(true);

        // Verificar descrição no arquivo Roles
    logger.info "selected_system: ${selected_system}"
    logger.info "dataRoles: ${dataRoles}"
    
    def roleDescription = dataRoles.Resources.find { it.name == selected_system }?.descriptions?.find { it.value }?.value
    if (roleDescription) {
        def cfRoleDesc = getFieldByName("System - IAM")
        cfRoleDesc.setDescription(roleDescription)
        cfRoleDesc.setHidden(false)
    } else {
        def cfRoleDesc = getFieldByName("System - IAM")
        cfRoleDesc.setDescription("")
    }
}

//gives url for form on Teams - zoom/ meet

def fnd = getFieldByName("System - IAM").value
if(fnd == "Ferramentas de Web Meeting: Google Meet / Zoom"){
    getFieldByName("SDSD: TermosCondicoes").setHidden(false).setRequired(true)
    getFieldByName("SDSD: TermosForm").setHidden(false).setRequired(true).setReadOnly(true).setFormValue("https://forms.office.com/e/ERgnrcuABE")
    
}
//gives url for form on Teams - instant message WhatsAppWeb
else if(fnd == "Ferramentas de Instant Messaging: Whatsapp WEB"){
    getFieldByName("SDSD: TermosCondicoes").setHidden(false).setRequired(true)
    getFieldByName("SDSD: TermosForm").setHidden(false).setRequired(true).setReadOnly(true).setFormValue("https://forms.office.com/e/j6FD4y0Zfc")
}
//gives url for form on Teams - Slack
else if(fnd == "Ferramentas de InteractiveApps: Slack"){
    getFieldByName("SDSD: TermosCondicoes").setHidden(false).setRequired(true)
    getFieldByName("SDSD: TermosForm").setHidden(false).setRequired(true).setReadOnly(true).setFormValue("https://forms.office.com/e/j6FD4y0Zfc")
}

//gives url of form om teams - Google Docs
else if (fnd == "Ferramentas de Filesharing - Google Docs"){
    getFieldByName("SDSD: TermosCondicoes").setHidden(false).setRequired(true)
    getFieldByName("SDSD: TermosForm").setHidden(false).setRequired(true).setReadOnly(true).setFormValue("https://forms.office.com/e/j6FD4y0Zfc?origin=lprLink")
    
}

//erase fields if not required.
else if(
    fnd !== "Ferramentas de Web Meeting: Google Meet / Zoom" ||
    fnd !== "Ferramentas de Instant Messaging: Whatsapp WEB" ||
    fnd !== "Ferramentas de Filesharing - Google Docs" ||
    fnd !== "Ferramentas de InteractiveApps: Slack"
    ){
    getFieldByName("SDSD: TermosCondicoes").setHidden(true).setRequired(false)
    getFieldByName("SDSD: TermosForm").setHidden(true).setRequired(false)
}



