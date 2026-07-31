import com.atlassian.jira.component.ComponentAccessor
import groovy.json.JsonSlurperClassic

def singleSelect = getFieldById(getFieldChanged());
def selected_system = singleSelect.getValue();
def jsonApp = new File("IAM\\Applications.json").getText('UTF-8');
def dataApp = new JsonSlurperClassic().parseText(jsonApp);
def jsonEnt = new File("IAM\\Entitlements.json").getText('UTF-8');
def dataEnt = new JsonSlurperClassic().parseText(jsonEnt);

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
}else{
    def cf = getFieldByName("Entitlements - IAM")
    cf.setRequired(false);
    cf.setHidden(true);
}