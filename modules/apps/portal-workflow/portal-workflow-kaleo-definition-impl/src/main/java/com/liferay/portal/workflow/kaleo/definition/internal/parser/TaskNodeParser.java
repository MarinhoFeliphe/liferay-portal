/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.workflow.kaleo.definition.internal.parser;

import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.xml.Element;
import com.liferay.portal.workflow.kaleo.definition.Node;
import com.liferay.portal.workflow.kaleo.definition.NodeType;
import com.liferay.portal.workflow.kaleo.definition.Task;
import com.liferay.portal.workflow.kaleo.definition.TaskForm;
import com.liferay.portal.workflow.kaleo.definition.TaskFormReference;
import com.liferay.portal.workflow.kaleo.definition.Timer;
import com.liferay.portal.workflow.kaleo.definition.internal.parser.util.NodeParserUtil;
import com.liferay.portal.workflow.kaleo.definition.parser.NodeParser;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.osgi.service.component.annotations.Component;

/**
 * @author Feliphe Marinho
 */
@Component(service = NodeParser.class)
public class TaskNodeParser implements NodeParser<Task> {

	@Override
	public NodeType getNodeType() {
		return NodeType.TASK;
	}

	@Override
	public Task parse(Element element) throws PortalException {
		Task task = new Task(
			element.elementTextTrim("name"),
			StringUtil.trim(element.elementText("description")));

		task.setMetadata(element.elementTextTrim("metadata"));

		NodeParserUtil.parseActionsElement(element.element("actions"), task);

		Element assignmentsElement = element.element("assignments");

		if (assignmentsElement != null) {
			task.setAssignments(
				NodeParserUtil.parseAssignments(assignmentsElement));
		}

		task.setLabelMap(NodeParserUtil.parseLabels(element.element("labels")));

		_parseTaskFormsElements(element.element("task-forms"), task);

		_parseTaskTimerElements(element.element("task-timers"), task);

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
		throws PortalException {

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

}