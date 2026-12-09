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
import com.liferay.portal.workflow.kaleo.definition.Assignment;
import com.liferay.portal.workflow.kaleo.definition.RoleAssignment;
import com.liferay.portal.workflow.kaleo.definition.Task;
import com.liferay.portal.workflow.kaleo.definition.TaskForm;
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
public class TaskNodeParserTest {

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
		String formDefinition = RandomTestUtil.randomString();
		String metadata = RandomTestUtil.randomString();
		String name = RandomTestUtil.randomString();
		long roleId = RandomTestUtil.randomLong();
		String taskFormName = RandomTestUtil.randomString();
		String timerName = RandomTestUtil.randomString();

		Document document = SAXReaderUtil.read(
			StringBundler.concat(
				"<task><actions><action><name>", actionName, "</name><script>",
				RandomTestUtil.randomString(),
				"</script><script-language>groovy</script-language>",
				"</action></actions><assignments><roles><role><role-id>",
				roleId, "</role-id></role></roles></assignments><description>",
				description, "</description><metadata>", metadata,
				"</metadata><name>", name,
				"</name><task-forms><task-form><form-definition>",
				formDefinition, "</form-definition><name>", taskFormName,
				"</name></task-form></task-forms><task-timers><task-timer>",
				"<name>", timerName, "</name><delay><duration>",
				RandomTestUtil.randomInt(),
				"</duration><scale>minute</scale></delay></task-timer>",
				"</task-timers></task>"));

		Task task = _taskNodeParser.parse(document.getRootElement());

		Set<Action> actions = task.getActions();

		Assert.assertEquals(actions.toString(), 1, actions.size());

		for (Action action : actions) {
			Assert.assertEquals(actionName, action.getName());
		}

		Set<Assignment> assignments = task.getAssignments();

		Assert.assertEquals(assignments.toString(), 1, assignments.size());

		for (Assignment assignment : assignments) {
			RoleAssignment roleAssignment = (RoleAssignment)assignment;

			Assert.assertEquals(roleId, roleAssignment.getRoleId());
		}

		Assert.assertEquals(description, task.getDescription());
		Assert.assertEquals(metadata, task.getMetadata());
		Assert.assertEquals(name, task.getName());

		Set<TaskForm> taskForms = task.getTaskForms();

		Assert.assertEquals(taskForms.toString(), 1, taskForms.size());

		for (TaskForm taskForm : taskForms) {
			Assert.assertEquals(formDefinition, taskForm.getFormDefinition());
			Assert.assertEquals(taskFormName, taskForm.getName());
		}

		Set<Timer> timers = task.getTimers();

		Assert.assertEquals(timers.toString(), 1, timers.size());

		for (Timer timer : timers) {
			Assert.assertFalse(timer.isBlocking());
			Assert.assertEquals(timerName, timer.getName());
		}
	}

	private final TaskNodeParser _taskNodeParser = new TaskNodeParser();

}