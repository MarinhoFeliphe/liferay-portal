/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.workflow.kaleo.definition.internal.parser;

import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.workflow.WorkflowDefinitionFileException;
import com.liferay.portal.kernel.workflow.WorkflowException;
import com.liferay.portal.kernel.xml.Document;
import com.liferay.portal.kernel.xml.Element;
import com.liferay.portal.kernel.xml.SAXReaderUtil;
import com.liferay.portal.workflow.kaleo.definition.AIDecision;
import com.liferay.portal.workflow.kaleo.definition.AIHubAgent;
import com.liferay.portal.workflow.kaleo.definition.AskAHuman;
import com.liferay.portal.workflow.kaleo.definition.Condition;
import com.liferay.portal.workflow.kaleo.definition.Definition;
import com.liferay.portal.workflow.kaleo.definition.Fork;
import com.liferay.portal.workflow.kaleo.definition.HTTPRequestNode;
import com.liferay.portal.workflow.kaleo.definition.Join;
import com.liferay.portal.workflow.kaleo.definition.JoinXor;
import com.liferay.portal.workflow.kaleo.definition.LLM;
import com.liferay.portal.workflow.kaleo.definition.Node;
import com.liferay.portal.workflow.kaleo.definition.ServiceNode;
import com.liferay.portal.workflow.kaleo.definition.Setting;
import com.liferay.portal.workflow.kaleo.definition.State;
import com.liferay.portal.workflow.kaleo.definition.Task;
import com.liferay.portal.workflow.kaleo.definition.TaskForm;
import com.liferay.portal.workflow.kaleo.definition.TaskFormReference;
import com.liferay.portal.workflow.kaleo.definition.Timer;
import com.liferay.portal.workflow.kaleo.definition.Transition;
import com.liferay.portal.workflow.kaleo.definition.internal.parser.util.NodeParserUtil;
import com.liferay.portal.workflow.kaleo.definition.parser.WorkflowModelParser;
import com.liferay.portal.workflow.kaleo.definition.util.WorkflowDefinitionContentUtil;

import java.io.InputStream;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Michael C. Han
 * @author Marcellus Tavares
 * @author Eduardo Lundgren
 */
@Component(service = WorkflowModelParser.class)
public class XMLWorkflowModelParser implements WorkflowModelParser {

	@Override
	public Definition parse(long companyId, InputStream inputStream)
		throws WorkflowException {

		if (!FeatureFlagManagerUtil.isEnabled(companyId, "LPD-49856")) {
			return parse(inputStream);
		}

		try {
			return _parse(companyId, StringUtil.read(inputStream));
		}
		catch (Exception exception) {
			throw new WorkflowDefinitionFileException(
				"Unable to parse definition", exception);
		}
	}

	@Override
	public Definition parse(long companyId, String content)
		throws WorkflowException {

		if (!FeatureFlagManagerUtil.isEnabled(companyId, "LPD-49856")) {
			return parse(content);
		}

		try {
			return _parse(companyId, content);
		}
		catch (Exception exception) {
			throw new WorkflowDefinitionFileException(
				"Unable to parse definition", exception);
		}
	}

	@Override
	public Definition parse(String content) throws WorkflowException {
		try {
			Document document = SAXReaderUtil.read(
				WorkflowDefinitionContentUtil.toXML(content), _validate);

			return _parse(document);
		}
		catch (Exception exception) {
			throw new WorkflowDefinitionFileException(
				"Unable to parse definition", exception);
		}
	}

	@Override
	public void setValidate(boolean validate) {
		_validate = validate;
	}

	@Activate
	protected void activate(Map<String, Object> properties) {
		_validate = GetterUtil.getBoolean(properties.get("validating"), true);
	}

	private void _addTextElement(
		Element element, String elementName, String text) {

		Element childElement = element.addElement(elementName);

		childElement.addText(text);
	}

	private String _normalizeJSONObjectJSON(String json) throws Exception {
		if (Validator.isNull(json)) {
			return json;
		}

		return _jsonFactory.createJSONObject(
			json
		).toString();
	}

	private Definition _parse(Document document) throws Exception {
		Element rootElement = document.getRootElement();

		String name = rootElement.elementTextTrim("name");
		String description = StringUtil.trim(
			rootElement.elementText("description"));
		int version = GetterUtil.getInteger(
			rootElement.elementTextTrim("version"));

		Definition definition = new Definition(
			name, description, document.formattedString(), version);

		List<Element> aiDecisionElements = rootElement.elements("ai-decision");

		for (Element aiDecisionElement : aiDecisionElements) {
			definition.addNode(_parseAIDecision(aiDecisionElement));
		}

		List<Element> aiHubAgentElements = rootElement.elements("ai-hub-agent");

		for (Element aiHubAgentElement : aiHubAgentElements) {
			definition.addNode(_parseAIHubAgent(aiHubAgentElement));
		}

		List<Element> askAHumanElements = rootElement.elements("ask-a-human");

		for (Element askAHumanElement : askAHumanElements) {
			definition.addNode(_parseAskAHuman(askAHumanElement));
		}

		List<Element> conditionElements = rootElement.elements("condition");

		for (Element conditionElement : conditionElements) {
			definition.addNode(_parseCondition(conditionElement));
		}

		List<Element> forkElements = rootElement.elements("fork");

		for (Element forkElement : forkElements) {
			definition.addNode(_parseFork(forkElement));
		}

		List<Element> httpRequestElements = rootElement.elements(
			"http-request");

		for (Element httpRequestElement : httpRequestElements) {
			definition.addNode(_parseHTTPRequestNode(httpRequestElement));
		}

		List<Element> joinElements = rootElement.elements("join");

		for (Element joinElement : joinElements) {
			definition.addNode(_parseJoin(joinElement));
		}

		List<Element> joinXorElements = rootElement.elements("join-xor");

		for (Element joinXorElement : joinXorElements) {
			definition.addNode(_parseJoinXor(joinXorElement));
		}

		List<Element> llmElements = rootElement.elements("llm");

		for (Element llmElement : llmElements) {
			definition.addNode(_parseLLM(llmElement));
		}

		List<Element> serviceElements = rootElement.elements("service");

		for (Element serviceElement : serviceElements) {
			definition.addNode(_parseServiceNode(serviceElement));
		}

		List<Element> stateElements = rootElement.elements("state");

		for (Element stateElement : stateElements) {
			definition.addNode(_parseState(stateElement));
		}

		List<Element> taskElements = rootElement.elements("task");

		for (Element taskElement : taskElements) {
			definition.addNode(_parseTask(taskElement));
		}

		_parseTransitions(
			definition, aiDecisionElements, aiHubAgentElements,
			askAHumanElements, conditionElements, forkElements,
			httpRequestElements, joinElements, joinXorElements, llmElements,
			serviceElements, stateElements, taskElements);

		return definition;
	}

	private Definition _parse(long companyId, String content) throws Exception {
		Document document = SAXReaderUtil.read(
			WorkflowDefinitionContentUtil.toXML(content), _validate);

		for (Element element :
				TransformUtil.transform(
					document.selectNodes("//*[local-name()='role']"),
					node -> (Element)node)) {

			if (Validator.isNotNull(
					element.elementTextTrim("role-external-reference-code"))) {

				continue;
			}

			long roleId = GetterUtil.getLong(
				element.elementTextTrim("role-id"));

			Role role = _roleLocalService.fetchRole(roleId);

			if ((role == null) || (role.getCompanyId() != companyId)) {
				continue;
			}

			element.clearContent();

			_addTextElement(
				element, "role-external-reference-code",
				role.getExternalReferenceCode());
			_addTextElement(element, "role-type", role.getTypeLabel());

			_addTextElement(element, "role-id", String.valueOf(roleId));
		}

		for (Element element :
				TransformUtil.transform(
					document.selectNodes("//*[local-name()='user']"),
					node -> (Element)node)) {

			if (Validator.isNotNull(
					element.elementTextTrim("user-external-reference-code"))) {

				continue;
			}

			long userId = GetterUtil.getLong(
				element.elementTextTrim("user-id"));

			User user = _userLocalService.fetchUser(userId);

			if ((user == null) || (user.getCompanyId() != companyId)) {
				continue;
			}

			element.clearContent();

			_addTextElement(
				element, "user-external-reference-code",
				user.getExternalReferenceCode());
			_addTextElement(element, "user-id", String.valueOf(userId));
		}

		return _parse(document);
	}

	private AIDecision _parseAIDecision(Element aiDecisionElement)
		throws Exception {

		AIDecision aiDecision = new AIDecision(
			StringUtil.trim(aiDecisionElement.elementText("description")),
			aiDecisionElement.elementTextTrim("name"));

		aiDecision.setLabelMap(
			NodeParserUtil.parseLabels(aiDecisionElement.element("labels")));
		aiDecision.setMetadata(aiDecisionElement.elementTextTrim("metadata"));

		Set<Setting> settings = new HashSet<>();

		NodeParserUtil.addJSONArraySetting(
			aiDecisionElement, "input-variables", "inputVariables", settings);

		String modelName = aiDecisionElement.elementTextTrim("model-name");

		if (modelName != null) {
			settings.add(new Setting("modelName", modelName));
		}

		String modelProvider = aiDecisionElement.elementTextTrim(
			"model-provider");

		if (modelProvider != null) {
			settings.add(new Setting("modelProvider", modelProvider));
		}

		NodeParserUtil.addJSONArraySetting(
			aiDecisionElement, "output-variables", "outputVariables", settings);
		NodeParserUtil.addJSONArraySetting(
			aiDecisionElement, "parameters", "parameters", settings);

		settings.add(
			new Setting("prompt", aiDecisionElement.elementTextTrim("prompt")));

		String rag = aiDecisionElement.elementTextTrim("rag");

		if (rag != null) {
			settings.add(new Setting("rag", rag));
		}

		NodeParserUtil.addJSONArraySetting(
			aiDecisionElement, "tools", "tools", settings);

		settings.add(
			new Setting(
				"userMessage",
				aiDecisionElement.elementTextTrim("user-message")));

		aiDecision.setSettings(settings);

		return aiDecision;
	}

	private AIHubAgent _parseAIHubAgent(Element aiHubAgentElement)
		throws Exception {

		AIHubAgent aiHubAgent = new AIHubAgent(
			StringUtil.trim(aiHubAgentElement.elementText("description")),
			aiHubAgentElement.elementTextTrim("name"));

		aiHubAgent.setLabelMap(
			NodeParserUtil.parseLabels(aiHubAgentElement.element("labels")));
		aiHubAgent.setMetadata(aiHubAgentElement.elementTextTrim("metadata"));

		Set<Setting> settings = new HashSet<>();

		String agentDefinitionExternalReferenceCode =
			aiHubAgentElement.elementTextTrim(
				"agent-definition-external-reference-code");

		if (agentDefinitionExternalReferenceCode != null) {
			settings.add(
				new Setting(
					"agentDefinitionExternalReferenceCode",
					agentDefinitionExternalReferenceCode));
		}

		NodeParserUtil.addJSONArraySetting(
			aiHubAgentElement, "input-variables", "inputVariables", settings);
		NodeParserUtil.addJSONArraySetting(
			aiHubAgentElement, "output-variables", "outputVariables", settings);

		String timeout = aiHubAgentElement.elementTextTrim("timeout");

		if (timeout != null) {
			settings.add(new Setting("timeout", timeout));
		}

		aiHubAgent.setSettings(settings);

		return aiHubAgent;
	}

	private AskAHuman _parseAskAHuman(Element askAHumanElement)
		throws Exception {

		AskAHuman askAHuman = new AskAHuman(
			StringUtil.trim(askAHumanElement.elementText("description")),
			askAHumanElement.elementTextTrim("name"));

		askAHuman.setLabelMap(
			NodeParserUtil.parseLabels(askAHumanElement.element("labels")));
		askAHuman.setMetadata(askAHumanElement.elementTextTrim("metadata"));

		Set<Setting> settings = new HashSet<>();

		NodeParserUtil.addJSONArraySetting(
			askAHumanElement, "input-variables", "inputVariables", settings);
		NodeParserUtil.addJSONArraySetting(
			askAHumanElement, "output-variables", "outputVariables", settings);

		String question = _normalizeJSONObjectJSON(
			askAHumanElement.elementTextTrim("question"));

		if (question != null) {
			settings.add(new Setting("question", question));
		}

		askAHuman.setSettings(settings);

		return askAHuman;
	}

	private Condition _parseCondition(Element conditionElement)
		throws Exception {

		String name = conditionElement.elementTextTrim("name");
		String description = StringUtil.trim(
			conditionElement.elementText("description"));
		String script = conditionElement.elementText("script");
		String scriptLanguage = conditionElement.elementTextTrim(
			"script-language");
		String scriptRequiredContexts = conditionElement.elementTextTrim(
			"script-required-contexts");

		Condition condition = new Condition(
			name, description, script, scriptLanguage, scriptRequiredContexts);

		condition.setMetadata(conditionElement.elementTextTrim("metadata"));

		Element actionsElement = conditionElement.element("actions");

		NodeParserUtil.parseActionsElement(actionsElement, condition);

		condition.setLabelMap(
			NodeParserUtil.parseLabels(conditionElement.element("labels")));

		Element timersElement = conditionElement.element("timers");

		NodeParserUtil.parseTimerElements(timersElement, condition);

		return condition;
	}

	private Fork _parseFork(Element forkElement) throws Exception {
		String name = forkElement.elementTextTrim("name");
		String description = StringUtil.trim(
			forkElement.elementText("description"));

		Fork fork = new Fork(name, description);

		fork.setMetadata(forkElement.elementTextTrim("metadata"));

		Element actionsElement = forkElement.element("actions");

		NodeParserUtil.parseActionsElement(actionsElement, fork);

		fork.setLabelMap(
			NodeParserUtil.parseLabels(forkElement.element("labels")));

		Element timersElement = forkElement.element("timers");

		NodeParserUtil.parseTimerElements(timersElement, fork);

		return fork;
	}

	private HTTPRequestNode _parseHTTPRequestNode(Element httpRequestElement)
		throws Exception {

		HTTPRequestNode httpRequestNode = new HTTPRequestNode(
			StringUtil.trim(httpRequestElement.elementText("description")),
			httpRequestElement.elementTextTrim("name"));

		httpRequestNode.setLabelMap(
			NodeParserUtil.parseLabels(httpRequestElement.element("labels")));
		httpRequestNode.setMetadata(
			httpRequestElement.elementTextTrim("metadata"));

		Set<Setting> settings = new HashSet<>();

		String httpMethod = httpRequestElement.elementTextTrim("http-method");

		if (httpMethod != null) {
			settings.add(new Setting("httpMethod", httpMethod));
		}

		NodeParserUtil.addJSONArraySetting(
			httpRequestElement, "input-variables", "inputVariables", settings);
		NodeParserUtil.addJSONArraySetting(
			httpRequestElement, "output-variables", "outputVariables",
			settings);

		String requestBody = httpRequestElement.elementText("request-body");

		if (requestBody != null) {
			settings.add(
				new Setting("requestBody", StringUtil.trim(requestBody)));
		}

		String timeout = httpRequestElement.elementTextTrim("timeout");

		if (timeout != null) {
			settings.add(new Setting("timeout", timeout));
		}

		settings.add(
			new Setting("url", httpRequestElement.elementTextTrim("url")));

		httpRequestNode.setSettings(settings);

		return httpRequestNode;
	}

	private Join _parseJoin(Element joinElement) throws Exception {
		String name = joinElement.elementTextTrim("name");
		String description = StringUtil.trim(
			joinElement.elementText("description"));

		Join join = new Join(name, description);

		join.setMetadata(joinElement.elementTextTrim("metadata"));

		Element actionsElement = joinElement.element("actions");

		NodeParserUtil.parseActionsElement(actionsElement, join);

		join.setLabelMap(
			NodeParserUtil.parseLabels(joinElement.element("labels")));

		Element timersElement = joinElement.element("timers");

		NodeParserUtil.parseTimerElements(timersElement, join);

		return join;
	}

	private JoinXor _parseJoinXor(Element joinXorElement) throws Exception {
		String name = joinXorElement.elementTextTrim("name");
		String description = StringUtil.trim(
			joinXorElement.elementText("description"));

		JoinXor joinXor = new JoinXor(name, description);

		joinXor.setMetadata(joinXorElement.elementTextTrim("metadata"));

		Element actionsElement = joinXorElement.element("actions");

		NodeParserUtil.parseActionsElement(actionsElement, joinXor);

		joinXor.setLabelMap(
			NodeParserUtil.parseLabels(joinXorElement.element("labels")));

		Element timersElement = joinXorElement.element("timers");

		NodeParserUtil.parseTimerElements(timersElement, joinXor);

		return joinXor;
	}

	private LLM _parseLLM(Element llmElement) throws Exception {
		LLM llm = new LLM(
			StringUtil.trim(llmElement.elementText("description")),
			llmElement.elementTextTrim("name"));

		llm.setLabelMap(
			NodeParserUtil.parseLabels(llmElement.element("labels")));

		llm.setMetadata(llmElement.elementTextTrim("metadata"));

		Set<Setting> settings = new HashSet<>();

		NodeParserUtil.addJSONArraySetting(
			llmElement, "input-variables", "inputVariables", settings);

		String modelLocation = llmElement.elementTextTrim("model-location");

		if (modelLocation != null) {
			settings.add(new Setting("modelLocation", modelLocation));
		}

		String modelName = llmElement.elementTextTrim("model-name");

		if (modelName != null) {
			settings.add(new Setting("modelName", modelName));
		}

		String modelProvider = llmElement.elementTextTrim("model-provider");

		if (modelProvider != null) {
			settings.add(new Setting("modelProvider", modelProvider));
		}

		NodeParserUtil.addJSONArraySetting(
			llmElement, "output-variables", "outputVariables", settings);
		NodeParserUtil.addJSONArraySetting(
			llmElement, "parameters", "parameters", settings);

		settings.add(
			new Setting("prompt", llmElement.elementTextTrim("prompt")));

		String rag = llmElement.elementTextTrim("rag");

		if (rag != null) {
			settings.add(new Setting("rag", rag));
		}

		NodeParserUtil.addJSONArraySetting(
			llmElement, "tools", "tools", settings);

		settings.add(
			new Setting(
				"userMessage", llmElement.elementTextTrim("user-message")));

		llm.setSettings(settings);

		return llm;
	}

	private ServiceNode _parseServiceNode(Element serviceElement)
		throws Exception {

		ServiceNode serviceNode = new ServiceNode(
			StringUtil.trim(serviceElement.elementText("description")),
			serviceElement.elementTextTrim("name"));

		serviceNode.setLabelMap(
			NodeParserUtil.parseLabels(serviceElement.element("labels")));

		serviceNode.setMetadata(serviceElement.elementTextTrim("metadata"));

		Set<Setting> settings = new HashSet<>();

		NodeParserUtil.addJSONArraySetting(
			serviceElement, "input-variables", "inputVariables", settings);

		settings.add(
			new Setting(
				"javaDelegate",
				serviceElement.elementTextTrim("java-delegate")));

		NodeParserUtil.addJSONArraySetting(
			serviceElement, "output-variables", "outputVariables", settings);

		serviceNode.setSettings(settings);

		return serviceNode;
	}

	private State _parseState(Element stateElement) throws Exception {
		String name = stateElement.elementTextTrim("name");
		String description = StringUtil.trim(
			stateElement.elementText("description"));
		boolean initial = GetterUtil.getBoolean(
			stateElement.elementTextTrim("initial"));

		State state = new State(name, description, initial);

		state.setMetadata(stateElement.elementTextTrim("metadata"));

		Element actionsElement = stateElement.element("actions");

		NodeParserUtil.parseActionsElement(actionsElement, state);

		state.setLabelMap(
			NodeParserUtil.parseLabels(stateElement.element("labels")));

		Element timersElement = stateElement.element("timers");

		NodeParserUtil.parseTimerElements(timersElement, state);

		return state;
	}

	private Task _parseTask(Element taskElement) throws Exception {
		String name = taskElement.elementTextTrim("name");
		String description = StringUtil.trim(
			taskElement.elementText("description"));

		Task task = new Task(name, description);

		task.setMetadata(taskElement.elementTextTrim("metadata"));

		Element actionsElement = taskElement.element("actions");

		NodeParserUtil.parseActionsElement(actionsElement, task);

		Element assignmentsElement = taskElement.element("assignments");

		if (assignmentsElement != null) {
			task.setAssignments(
				NodeParserUtil.parseAssignments(assignmentsElement));
		}

		task.setLabelMap(
			NodeParserUtil.parseLabels(taskElement.element("labels")));

		Element formsElement = taskElement.element("task-forms");

		_parseTaskFormsElements(formsElement, task);

		Element timersElement = taskElement.element("task-timers");

		_parseTaskTimerElements(timersElement, task);

		return task;
	}

	private void _parseTaskFormsElements(Element taskFormsElement, Task task) {
		if (taskFormsElement == null) {
			return;
		}

		List<Element> taskFormElements = taskFormsElement.elements("task-form");

		if (ListUtil.isEmpty(taskFormElements)) {
			return;
		}

		for (Element taskFormElement : taskFormElements) {
			String name = taskFormElement.elementTextTrim("name");

			int priority = GetterUtil.getInteger(
				taskFormElement.elementTextTrim("priority"));

			TaskForm taskForm = new TaskForm(name, priority);

			String description = StringUtil.trim(
				taskFormElement.elementText("description"));

			if (Validator.isNotNull(description)) {
				taskForm.setDescription(description);
			}

			String formDefinition = taskFormElement.elementTextTrim(
				"form-definition");

			if (Validator.isNotNull(formDefinition)) {
				taskForm.setFormDefinition(formDefinition);
			}
			else {
				Element formReferenceElement = taskFormElement.element(
					"form-reference");

				TaskFormReference taskFormReference = new TaskFormReference();

				taskFormReference.setCompanyId(
					GetterUtil.getLong(
						formReferenceElement.elementTextTrim("company-id")));
				taskFormReference.setGroupId(
					GetterUtil.getLong(
						formReferenceElement.elementTextTrim("group-id")));
				taskFormReference.setFormId(
					GetterUtil.getLong(
						formReferenceElement.elementTextTrim("form-id")));
				taskFormReference.setFormUuid(
					formReferenceElement.elementTextTrim("form-uuid"));

				taskForm.setTaskFormReference(taskFormReference);
			}

			String metadata = taskFormElement.elementTextTrim("metadata");

			if (Validator.isNotNull(metadata)) {
				taskForm.setMetadata(metadata);
			}

			task.addTaskForm(taskForm);
		}
	}

	private void _parseTaskTimerElements(Element taskTimersElement, Node node)
		throws Exception {

		if (taskTimersElement == null) {
			return;
		}

		List<Element> taskTimerElements = taskTimersElement.elements(
			"task-timer");

		if (taskTimerElements.isEmpty()) {
			return;
		}

		Set<Timer> timers = new HashSet<>();

		for (Element timerElement : taskTimerElements) {
			Timer timer = NodeParserUtil.parseTimerElement(timerElement, true);

			timers.add(timer);
		}

		node.setTimers(timers);
	}

	private void _parseTransition(Definition definition, Element nodeElement)
		throws Exception {

		String sourceName = nodeElement.elementTextTrim("name");

		Element transitionsElement = nodeElement.element("transitions");

		if (transitionsElement == null) {
			return;
		}

		Node sourceNode = definition.getNode(sourceName);

		List<Element> transitionElements = transitionsElement.elements(
			"transition");

		for (Element transitionElement : transitionElements) {
			String transitionName = transitionElement.elementTextTrim("name");

			String targetName = transitionElement.elementTextTrim("target");

			Node targetNode = definition.getNode(targetName);

			boolean defaultValue = GetterUtil.getBoolean(
				transitionElement.elementTextTrim("default"), true);

			Transition transition = new Transition(
				defaultValue,
				NodeParserUtil.parseLabels(transitionElement.element("labels")),
				transitionName, sourceNode, targetNode);

			Element timerElement = transitionElement.element("timer");

			if (timerElement != null) {
				Timer timer = NodeParserUtil.parseTimerElement(
					timerElement, false);

				transition.setTimers(timer);
			}

			sourceNode.addOutgoingTransition(transition);

			if (targetNode == null) {
				continue;
			}

			targetNode.addIncomingTransition(transition);
		}
	}

	private void _parseTransitions(
			Definition definition, List<Element> aiDecisionElements,
			List<Element> aiHubAgentElements, List<Element> askAHumanElements,
			List<Element> conditionElements, List<Element> forkElements,
			List<Element> httpRequestElements, List<Element> joinElements,
			List<Element> joinXorElements, List<Element> llmElements,
			List<Element> serviceElements, List<Element> stateElements,
			List<Element> taskElements)
		throws Exception {

		for (Element aiDecisionElement : aiDecisionElements) {
			_parseTransition(definition, aiDecisionElement);
		}

		for (Element aiHubAgentElement : aiHubAgentElements) {
			_parseTransition(definition, aiHubAgentElement);
		}

		for (Element askAHumanElement : askAHumanElements) {
			_parseTransition(definition, askAHumanElement);
		}

		for (Element conditionElement : conditionElements) {
			_parseTransition(definition, conditionElement);
		}

		for (Element forkElement : forkElements) {
			_parseTransition(definition, forkElement);
		}

		for (Element httpRequestElement : httpRequestElements) {
			_parseTransition(definition, httpRequestElement);
		}

		for (Element joinElement : joinElements) {
			_parseTransition(definition, joinElement);
		}

		for (Element joinXorElement : joinXorElements) {
			_parseTransition(definition, joinXorElement);
		}

		for (Element llmElement : llmElements) {
			_parseTransition(definition, llmElement);
		}

		for (Element serviceElement : serviceElements) {
			_parseTransition(definition, serviceElement);
		}

		for (Element stateElement : stateElements) {
			_parseTransition(definition, stateElement);
		}

		for (Element taskElement : taskElements) {
			_parseTransition(definition, taskElement);
		}
	}

	@Reference
	private JSONFactory _jsonFactory;

	@Reference
	private RoleLocalService _roleLocalService;

	@Reference
	private UserLocalService _userLocalService;

	private boolean _validate;

}