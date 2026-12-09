/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.workflow.kaleo.definition.internal.parser;

import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.xml.Element;
import com.liferay.portal.workflow.kaleo.definition.NodeType;
import com.liferay.portal.workflow.kaleo.definition.State;
import com.liferay.portal.workflow.kaleo.definition.internal.parser.util.NodeParserUtil;
import com.liferay.portal.workflow.kaleo.definition.parser.NodeParser;

import org.osgi.service.component.annotations.Component;

/**
 * @author Feliphe Marinho
 */
@Component(service = NodeParser.class)
public class StateNodeParser implements NodeParser<State> {

	@Override
	public NodeType getNodeType() {
		return NodeType.STATE;
	}

	@Override
	public State parse(Element element) throws PortalException {
		String name = element.elementTextTrim("name");
		String description = StringUtil.trim(
			element.elementText("description"));
		boolean initial = GetterUtil.getBoolean(
			element.elementTextTrim("initial"));

		State state = new State(name, description, initial);

		state.setMetadata(element.elementTextTrim("metadata"));

		NodeParserUtil.parseActionsElement(element.element("actions"), state);

		state.setLabelMap(
			NodeParserUtil.parseLabels(element.element("labels")));

		NodeParserUtil.parseTimerElements(element.element("timers"), state);

		return state;
	}

}