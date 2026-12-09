/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.workflow.kaleo.definition.internal.parser.util;

import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.xml.Element;
import com.liferay.portal.workflow.kaleo.definition.Action;
import com.liferay.portal.workflow.kaleo.definition.ActionAware;
import com.liferay.portal.workflow.kaleo.definition.AddressRecipient;
import com.liferay.portal.workflow.kaleo.definition.AssigneesRecipient;
import com.liferay.portal.workflow.kaleo.definition.Assignment;
import com.liferay.portal.workflow.kaleo.definition.DelayDuration;
import com.liferay.portal.workflow.kaleo.definition.DurationScale;
import com.liferay.portal.workflow.kaleo.definition.Node;
import com.liferay.portal.workflow.kaleo.definition.Notification;
import com.liferay.portal.workflow.kaleo.definition.NotificationAware;
import com.liferay.portal.workflow.kaleo.definition.NotificationReceptionType;
import com.liferay.portal.workflow.kaleo.definition.ResourceActionAssignment;
import com.liferay.portal.workflow.kaleo.definition.RoleAssignment;
import com.liferay.portal.workflow.kaleo.definition.RoleRecipient;
import com.liferay.portal.workflow.kaleo.definition.ScriptAction;
import com.liferay.portal.workflow.kaleo.definition.ScriptAssignment;
import com.liferay.portal.workflow.kaleo.definition.ScriptRecipient;
import com.liferay.portal.workflow.kaleo.definition.Setting;
import com.liferay.portal.workflow.kaleo.definition.Timer;
import com.liferay.portal.workflow.kaleo.definition.UpdateStatusAction;
import com.liferay.portal.workflow.kaleo.definition.UserAssignment;
import com.liferay.portal.workflow.kaleo.definition.UserRecipient;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * @author Feliphe Marinho
 */
public class NodeParserUtil {

	public static void addJSONArraySetting(
			Element element, String elementName, String settingName,
			Set<Setting> settings)
		throws PortalException {

		String json = _normalizeJSONArrayJSON(
			element.elementTextTrim(elementName));

		if (json != null) {
			settings.add(new Setting(settingName, json));
		}
	}

	public static void parseActionsElement(Element actionsElement, Node node)
		throws PortalException {

		if (actionsElement == null) {
			return;
		}

		List<Element> actionElements = actionsElement.elements("action");

		_parseActionElements(actionElements, node);

		List<Element> notificationElements = actionsElement.elements(
			"notification");

		_parseNotificationElements(notificationElements, node);
	}

	public static Set<Assignment> parseAssignments(Element assignmentsElement)
		throws PortalException {

		if (assignmentsElement == null) {
			return Collections.emptySet();
		}

		Set<Assignment> assignments = new HashSet<>();

		Element resourceActionsElement = assignmentsElement.element(
			"resource-actions");

		if (resourceActionsElement != null) {
			List<Element> resourceActionElements =
				resourceActionsElement.elements("resource-action");

			for (Element resourceActionElement : resourceActionElements) {
				String actionId = resourceActionElement.getTextTrim();

				if (Validator.isNull(actionId)) {
					continue;
				}

				ResourceActionAssignment resourceActionAssignment =
					new ResourceActionAssignment(actionId);

				assignments.add(resourceActionAssignment);
			}
		}

		Element rolesElement = assignmentsElement.element("roles");

		if (rolesElement != null) {
			List<Element> roleAssignmentElements = rolesElement.elements(
				"role");

			for (Element roleAssignmentElement : roleAssignmentElements) {
				String name = roleAssignmentElement.elementTextTrim("name");
				String roleExternalReferenceCode =
					roleAssignmentElement.elementTextTrim(
						"role-external-reference-code");
				long roleId = GetterUtil.getLong(
					roleAssignmentElement.elementTextTrim("role-id"));
				String roleType = GetterUtil.getString(
					roleAssignmentElement.elementTextTrim("role-type"),
					RoleConstants.TYPE_REGULAR_LABEL);

				RoleAssignment roleAssignment = null;

				if (Validator.isNotNull(roleExternalReferenceCode)) {
					roleAssignment = new RoleAssignment(
						roleExternalReferenceCode, roleId, name,
						roleAssignmentElement.elementTextTrim("role-type"));
				}
				else if (Validator.isNotNull(name)) {
					roleAssignment = new RoleAssignment(name, roleType);

					roleAssignment.setAutoCreate(
						GetterUtil.getBoolean(
							roleAssignmentElement.elementTextTrim(
								"auto-create"),
							true));
				}
				else {
					roleAssignment = new RoleAssignment(roleId);
				}

				assignments.add(roleAssignment);
			}
		}

		List<Element> scriptedAssignmentElements = assignmentsElement.elements(
			"scripted-assignment");

		for (Element scriptedAssignmentElement : scriptedAssignmentElements) {
			String script = StringUtil.trim(
				scriptedAssignmentElement.elementText("script"));
			String scriptLanguage = scriptedAssignmentElement.elementTextTrim(
				"script-language");
			String scriptRequiredContexts =
				scriptedAssignmentElement.elementTextTrim(
					"script-required-contexts");

			ScriptAssignment scriptAssignment = new ScriptAssignment(
				script, scriptLanguage, scriptRequiredContexts);

			assignments.add(scriptAssignment);
		}

		List<Element> userAssignmentElements = assignmentsElement.elements(
			"user");

		for (Element userAssignmentElement : userAssignmentElements) {
			UserAssignment userAssignment = new UserAssignment(
				userAssignmentElement.elementTextTrim(
					"user-external-reference-code"),
				GetterUtil.getLong(
					userAssignmentElement.elementTextTrim("user-id")),
				userAssignmentElement.elementTextTrim("screen-name"),
				userAssignmentElement.elementTextTrim("email-address"));

			assignments.add(userAssignment);
		}

		return assignments;
	}

	public static Map<Locale, String> parseLabels(Element labelsElement) {
		if (labelsElement == null) {
			return Collections.emptyMap();
		}

		Map<Locale, String> labelMap = new HashMap<>();

		for (Element labelElement : labelsElement.elements()) {
			labelMap.put(
				LocaleUtil.fromLanguageId(
					labelElement.attributeValue("language-id")),
				labelElement.getTextTrim());
		}

		return labelMap;
	}

	public static Timer parseTimerElement(
			Element timerElement, boolean taskTimer)
		throws PortalException {

		String name = timerElement.elementTextTrim("name");
		String description = StringUtil.trim(
			timerElement.elementText("description"));
		boolean blocking = GetterUtil.getBoolean(
			timerElement.elementTextTrim("blocking"), !taskTimer);

		Timer timer = new Timer(name, description, blocking);

		Element delayElement = timerElement.element("delay");

		timer.setDelayDuration(_parseDelay(delayElement));

		if (!blocking) {
			Element recurrenceElement = timerElement.element("recurrence");

			timer.setRecurrence(_parseDelay(recurrenceElement));
		}

		Element timerActions = timerElement.element("timer-actions");

		_parseTimerActions(timerActions, timer);

		return timer;
	}

	public static void parseTimerElements(Element timersElement, Node node)
		throws PortalException {

		if (timersElement == null) {
			return;
		}

		List<Element> timerElements = timersElement.elements("timer");

		if (timerElements.isEmpty()) {
			return;
		}

		Set<Timer> timers = new HashSet<>();

		for (Element timerElement : timerElements) {
			Timer timer = parseTimerElement(timerElement, false);

			timers.add(timer);
		}

		node.setTimers(timers);
	}

	private static String _normalizeJSONArrayJSON(String json)
		throws PortalException {

		if (Validator.isNull(json)) {
			return json;
		}

		return JSONFactoryUtil.createJSONArray(
			json
		).toString();
	}

	private static void _parseActionElements(
			List<Element> actionElements, ActionAware actionAware)
		throws PortalException {

		if (actionElements.isEmpty()) {
			return;
		}

		Set<Action> actions = new HashSet<>();

		for (Element actionElement : actionElements) {
			String name = actionElement.elementTextTrim("name");
			String description = StringUtil.trim(
				actionElement.elementText("description"));
			String executionType = actionElement.elementTextTrim(
				"execution-type");
			int priority = GetterUtil.getInteger(
				actionElement.elementTextTrim("priority"));

			if (actionElement.element("script") != null) {
				String script = StringUtil.trim(
					actionElement.elementText("script"));
				String scriptLanguage = actionElement.elementTextTrim(
					"script-language");
				String scriptRequiredContexts = actionElement.elementTextTrim(
					"script-required-contexts");

				actions.add(
					new ScriptAction(
						name, description, executionType, script,
						scriptLanguage, scriptRequiredContexts, priority));
			}
			else if (actionElement.element("status") != null) {
				actions.add(
					new UpdateStatusAction(
						name, description, executionType,
						GetterUtil.getInteger(
							actionElement.elementText("status")),
						priority));
			}
		}

		actionAware.setActions(actions);
	}

	private static DelayDuration _parseDelay(Element delayElement)
		throws PortalException {

		if (delayElement == null) {
			return null;
		}

		double duration = GetterUtil.getDouble(
			delayElement.elementTextTrim("duration"));
		DurationScale durationScale = DurationScale.parse(
			delayElement.elementTextTrim("scale"));

		return new DelayDuration(duration, durationScale);
	}

	private static void _parseNotificationElements(
			List<Element> notificationElements,
			NotificationAware notificationAware)
		throws PortalException {

		if (notificationElements.isEmpty()) {
			return;
		}

		Set<Notification> notifications = new HashSet<>();

		for (Element notificationElement : notificationElements) {
			String name = notificationElement.elementTextTrim("name");
			String description = StringUtil.trim(
				notificationElement.elementText("description"));
			String executionType = notificationElement.elementTextTrim(
				"execution-type");
			String template = StringUtil.trim(
				notificationElement.elementText("template"));
			String templateLanguage = notificationElement.elementTextTrim(
				"template-language");

			Notification notification = new Notification(
				name, description, executionType, template, templateLanguage);

			List<Element> notificationTypeElements =
				notificationElement.elements("notification-type");

			for (Element notificationTypeElement : notificationTypeElements) {
				notification.addNotificationType(
					notificationTypeElement.getTextTrim());
			}

			List<Element> recipientsElements = notificationElement.elements(
				"recipients");

			for (Element recipientsElement : recipientsElements) {
				_parseRecipients(
					recipientsElement, notification,
					NotificationReceptionType.parse(
						recipientsElement.attributeValue("receptionType")));
			}

			notifications.add(notification);
		}

		notificationAware.setNotifications(notifications);
	}

	private static void _parseRecipients(
			Element recipientsElement, Notification notification,
			NotificationReceptionType notificationReceptionType)
		throws PortalException {

		if (recipientsElement == null) {
			return;
		}

		List<Element> addressRecipientElements = recipientsElement.elements(
			"address");

		for (Element addressRecipientElement : addressRecipientElements) {
			AddressRecipient addressRecipient = new AddressRecipient(
				addressRecipientElement.getTextTrim());

			addressRecipient.setNotificationReceptionType(
				notificationReceptionType);

			notification.addRecipients(addressRecipient);
		}

		Element assigneesRecipientElement = recipientsElement.element(
			"assignees");

		if (assigneesRecipientElement != null) {
			AssigneesRecipient assigneesRecipient = new AssigneesRecipient();

			assigneesRecipient.setNotificationReceptionType(
				notificationReceptionType);

			notification.addRecipients(assigneesRecipient);
		}

		Element rolesElement = recipientsElement.element("roles");

		if (rolesElement != null) {
			List<Element> roleReceipientElements = rolesElement.elements(
				"role");

			for (Element roleReceipientElement : roleReceipientElements) {
				String roleExternalReferenceCode =
					roleReceipientElement.elementTextTrim(
						"role-external-reference-code");
				long roleId = GetterUtil.getLong(
					roleReceipientElement.elementTextTrim("role-id"));
				String roleType = GetterUtil.getString(
					roleReceipientElement.elementTextTrim("role-type"),
					RoleConstants.TYPE_REGULAR_LABEL);

				RoleRecipient roleRecipient = null;

				if (Validator.isNotNull(roleExternalReferenceCode)) {
					roleRecipient = new RoleRecipient(
						roleExternalReferenceCode, roleId,
						roleReceipientElement.elementTextTrim("name"),
						roleReceipientElement.elementTextTrim("role-type"));
				}
				else if (roleId > 0) {
					roleRecipient = new RoleRecipient(roleId, roleType);
				}
				else {
					String name = roleReceipientElement.elementTextTrim("name");

					roleRecipient = new RoleRecipient(name, roleType);

					roleRecipient.setAutoCreate(
						GetterUtil.getBoolean(
							roleReceipientElement.elementTextTrim(
								"auto-create"),
							true));
				}

				roleRecipient.setNotificationReceptionType(
					notificationReceptionType);

				notification.addRecipients(roleRecipient);
			}
		}

		List<Element> scriptedRecipientElements = recipientsElement.elements(
			"scripted-recipient");

		for (Element scriptedRecipientElement : scriptedRecipientElements) {
			String script = scriptedRecipientElement.elementText("script");
			String scriptLanguage = scriptedRecipientElement.elementTextTrim(
				"script-language");
			String scriptRequiredContexts =
				scriptedRecipientElement.elementTextTrim(
					"script-required-contexts");

			ScriptRecipient scriptRecipient = new ScriptRecipient(
				script, scriptLanguage, scriptRequiredContexts);

			scriptRecipient.setNotificationReceptionType(
				notificationReceptionType);

			notification.addRecipients(scriptRecipient);
		}

		List<Element> userRecipientElements = recipientsElement.elements(
			"user");

		for (Element userRecipientElement : userRecipientElements) {
			UserRecipient userRecipient = new UserRecipient(
				userRecipientElement.elementTextTrim(
					"user-external-reference-code"),
				GetterUtil.getLong(
					userRecipientElement.elementTextTrim("user-id")),
				userRecipientElement.elementTextTrim("screen-name"),
				userRecipientElement.elementTextTrim("email-address"));

			userRecipient.setNotificationReceptionType(
				notificationReceptionType);

			notification.addRecipients(userRecipient);
		}
	}

	private static void _parseTimerActions(Element timersElement, Timer timer)
		throws PortalException {

		if (timersElement == null) {
			return;
		}

		List<Element> timerActionElements = timersElement.elements(
			"timer-action");

		_parseActionElements(timerActionElements, timer);

		List<Element> timerNotificationElements = timersElement.elements(
			"timer-notification");

		_parseNotificationElements(timerNotificationElements, timer);

		Element reassignmentsElement = timersElement.element("reassignments");

		if (reassignmentsElement != null) {
			Set<Assignment> assignments = parseAssignments(
				reassignmentsElement);

			timer.setReassignments(assignments);
		}
	}

}