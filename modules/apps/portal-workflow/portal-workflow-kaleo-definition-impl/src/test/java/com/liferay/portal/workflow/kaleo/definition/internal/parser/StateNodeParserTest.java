/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.workflow.kaleo.definition.internal.parser;

import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.xml.Document;
import com.liferay.portal.kernel.xml.SAXReaderUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.portal.workflow.kaleo.definition.Action;
import com.liferay.portal.workflow.kaleo.definition.State;
import com.liferay.portal.workflow.kaleo.definition.Timer;
import com.liferay.portal.xml.SAXReaderImpl;

import java.util.Set;

import org.junit.Assert;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Feliphe Marinho
 */
public class StateNodeParserTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@BeforeClass
	public static void setUpClass() {
		SAXReaderUtil saxReaderUtil = new SAXReaderUtil();

		saxReaderUtil.setSAXReader(new SAXReaderImpl());
	}

	@Test
	public void testParse() throws Exception {
		String actionName = RandomTestUtil.randomString();
		String description = RandomTestUtil.randomString();
		String metadata = RandomTestUtil.randomString();
		String name = RandomTestUtil.randomString();
		String timerName = RandomTestUtil.randomString();

		Document document = SAXReaderUtil.read(
			StringBundler.concat(
				"<state><actions><action><name>", actionName, "</name><script>",
				RandomTestUtil.randomString(),
				"</script><script-language>groovy</script-language>",
				"</action></actions><description>", description,
				"</description><initial>true</initial><metadata>", metadata,
				"</metadata><name>", name, "</name><timers><timer><name>",
				timerName, "</name><delay><duration>",
				RandomTestUtil.randomInt(),
				"</duration><scale>minute</scale></delay></timer></timers>",
				"</state>"));

		State state = _stateNodeParser.parse(document.getRootElement());

		Set<Action> actions = state.getActions();

		Assert.assertEquals(actions.toString(), 1, actions.size());

		for (Action action : actions) {
			Assert.assertEquals(actionName, action.getName());
		}

		Assert.assertEquals(description, state.getDescription());
		Assert.assertEquals(metadata, state.getMetadata());
		Assert.assertEquals(name, state.getName());
		Assert.assertTrue(state.isInitial());

		Set<Timer> timers = state.getTimers();

		Assert.assertEquals(timers.toString(), 1, timers.size());

		for (Timer timer : timers) {
			Assert.assertEquals(timerName, timer.getName());
		}
	}

	private final StateNodeParser _stateNodeParser = new StateNodeParser();

}