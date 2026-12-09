/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.workflow.kaleo.definition.internal.parser;

import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.xml.Element;
import com.liferay.portal.workflow.kaleo.definition.HTTPRequestNode;
import com.liferay.portal.workflow.kaleo.definition.NodeType;
import com.liferay.portal.workflow.kaleo.definition.Setting;
import com.liferay.portal.workflow.kaleo.definition.internal.parser.util.NodeParserUtil;
import com.liferay.portal.workflow.kaleo.definition.parser.NodeParser;

import java.util.HashSet;
import java.util.Set;

import org.osgi.service.component.annotations.Component;

/**
 * @author Feliphe Marinho
 */
@Component(service = NodeParser.class)
public class HTTPRequestNodeParser implements NodeParser<HTTPRequestNode> {

	@Override
	public NodeType getNodeType() {
		return NodeType.HTTP_REQUEST;
	}

	@Override
	public HTTPRequestNode parse(Element element) throws PortalException {
		HTTPRequestNode httpRequestNode = new HTTPRequestNode(
			StringUtil.trim(element.elementText("description")),
			element.elementTextTrim("name"));

		httpRequestNode.setLabelMap(
			NodeParserUtil.parseLabels(element.element("labels")));
		httpRequestNode.setMetadata(element.elementTextTrim("metadata"));

		Set<Setting> settings = new HashSet<>();

		String httpMethod = element.elementTextTrim("http-method");

		if (httpMethod != null) {
			settings.add(new Setting("httpMethod", httpMethod));
		}

		NodeParserUtil.addJSONArraySetting(
			element, "input-variables", "inputVariables", settings);
		NodeParserUtil.addJSONArraySetting(
			element, "output-variables", "outputVariables", settings);

		String requestBody = element.elementText("request-body");

		if (requestBody != null) {
			settings.add(
				new Setting("requestBody", StringUtil.trim(requestBody)));
		}

		String timeout = element.elementTextTrim("timeout");

		if (timeout != null) {
			settings.add(new Setting("timeout", timeout));
		}

		settings.add(new Setting("url", element.elementTextTrim("url")));

		httpRequestNode.setSettings(settings);

		return httpRequestNode;
	}

}