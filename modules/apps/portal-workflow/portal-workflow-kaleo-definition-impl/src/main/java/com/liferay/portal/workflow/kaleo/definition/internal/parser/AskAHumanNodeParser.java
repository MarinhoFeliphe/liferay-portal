/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.workflow.kaleo.definition.internal.parser;

import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.xml.Element;
import com.liferay.portal.workflow.kaleo.definition.AskAHuman;
import com.liferay.portal.workflow.kaleo.definition.NodeType;
import com.liferay.portal.workflow.kaleo.definition.Setting;
import com.liferay.portal.workflow.kaleo.definition.internal.parser.util.NodeParserUtil;
import com.liferay.portal.workflow.kaleo.definition.parser.NodeParser;

import java.util.HashSet;
import java.util.Set;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Feliphe Marinho
 */
@Component(service = NodeParser.class)
public class AskAHumanNodeParser implements NodeParser<AskAHuman> {

	@Override
	public NodeType getNodeType() {
		return NodeType.ASK_A_HUMAN;
	}

	@Override
	public AskAHuman parse(Element element) throws PortalException {
		AskAHuman askAHuman = new AskAHuman(
			StringUtil.trim(element.elementText("description")),
			element.elementTextTrim("name"));

		askAHuman.setLabelMap(
			NodeParserUtil.parseLabels(element.element("labels")));
		askAHuman.setMetadata(element.elementTextTrim("metadata"));

		Set<Setting> settings = new HashSet<>();

		NodeParserUtil.addJSONArraySetting(
			element, "input-variables", "inputVariables", settings);
		NodeParserUtil.addJSONArraySetting(
			element, "output-variables", "outputVariables", settings);

		String question = _normalizeJSONObjectJSON(
			element.elementTextTrim("question"));

		if (question != null) {
			settings.add(new Setting("question", question));
		}

		askAHuman.setSettings(settings);

		return askAHuman;
	}

	private String _normalizeJSONObjectJSON(String json)
		throws PortalException {

		if (Validator.isNull(json)) {
			return json;
		}

		return _jsonFactory.createJSONObject(
			json
		).toString();
	}

	@Reference
	private JSONFactory _jsonFactory;

}