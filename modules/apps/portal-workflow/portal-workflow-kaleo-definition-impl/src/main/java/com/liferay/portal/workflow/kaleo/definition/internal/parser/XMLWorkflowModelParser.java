/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.workflow.kaleo.definition.internal.parser;

import com.liferay.osgi.service.tracker.collections.map.ServiceReferenceMapperFactory;
import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMap;
import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMapFactory;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.workflow.WorkflowDefinitionFileException;
import com.liferay.portal.kernel.workflow.WorkflowException;
import com.liferay.portal.kernel.xml.Document;
import com.liferay.portal.kernel.xml.Element;
import com.liferay.portal.kernel.xml.SAXReaderUtil;
import com.liferay.portal.workflow.kaleo.definition.Definition;
import com.liferay.portal.workflow.kaleo.definition.Node;
import com.liferay.portal.workflow.kaleo.definition.Timer;
import com.liferay.portal.workflow.kaleo.definition.Transition;
import com.liferay.portal.workflow.kaleo.definition.exception.KaleoDefinitionValidationException;
import com.liferay.portal.workflow.kaleo.definition.internal.parser.util.NodeParserUtil;
import com.liferay.portal.workflow.kaleo.definition.parser.NodeParser;
import com.liferay.portal.workflow.kaleo.definition.parser.WorkflowModelParser;
import com.liferay.portal.workflow.kaleo.definition.util.WorkflowDefinitionContentUtil;

import java.io.InputStream;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.osgi.framework.BundleContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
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
	protected void activate(
		BundleContext bundleContext, Map<String, Object> properties) {

		_serviceTrackerMap = ServiceTrackerMapFactory.openSingleValueMap(
			bundleContext, NodeParser.class, null,
			ServiceReferenceMapperFactory.create(
				bundleContext,
				(nodeParser, emitter) -> emitter.emit(
					_getKey(
						nodeParser.getNamespaceURI(), nodeParser.getKey()))));

		_validate = GetterUtil.getBoolean(properties.get("validating"), true);
	}

	@Deactivate
	protected void deactivate() {
		_serviceTrackerMap.close();
	}

	private void _addTextElement(
		Element element, String elementName, String text) {

		Element childElement = element.addElement(elementName);

		childElement.addText(text);
	}

	private String _getKey(Element rootElement, Element nodeElement) {
		String namespaceURI = null;

		if (!Objects.equals(
				nodeElement.getNamespaceURI(), rootElement.getNamespaceURI())) {

			namespaceURI = nodeElement.getNamespaceURI();
		}

		return _getKey(
			namespaceURI,
			StringUtil.toUpperCase(
				StringUtil.replace(
					nodeElement.getName(), CharPool.DASH, CharPool.UNDERLINE)));
	}

	private String _getKey(String namespaceURI, String key) {
		if (Validator.isNull(namespaceURI)) {
			return key;
		}

		return StringBundler.concat(
			StringPool.OPEN_CURLY_BRACE, namespaceURI,
			StringPool.CLOSE_CURLY_BRACE, key);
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

		List<Element> nodeElements = ListUtil.sort(
			ListUtil.filter(
				rootElement.elements(),
				element -> !ArrayUtil.contains(
					new String[] {"description", "name", "version"},
					element.getName())),
			Comparator.comparing(Element::getName));

		for (Element nodeElement : nodeElements) {
			String key = _getKey(rootElement, nodeElement);

			NodeParser<Node> nodeParser = _serviceTrackerMap.getService(key);

			if (nodeParser == null) {
				throw new KaleoDefinitionValidationException.InvalidNodeType(
					key);
			}

			definition.addNode(nodeParser.parse(nodeElement));
		}

		for (Element nodeElement : nodeElements) {
			_parseTransition(definition, nodeElement);
		}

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

	@Reference
	private RoleLocalService _roleLocalService;

	private ServiceTrackerMap<String, NodeParser<Node>> _serviceTrackerMap;

	@Reference
	private UserLocalService _userLocalService;

	private boolean _validate;

}