# Workspace Learning Context QA

Scope: `web/src/views/student/course/Workspace`.

## 8.2 Layout Preservation

- Open a course workspace and confirm the top module entries remain: 基础学习, 思维导图, 课程PPT, 练习与考试, 知识图谱, 资源推送.
- In 基础学习, confirm the page still uses the existing left chapter list, center content area, and right digital human panel.
- Switch to 思维导图, 课程PPT, 练习与考试, 知识图谱, and 资源推送. Confirm each module still opens in the existing middle/full module area and does not introduce a new primary navigation model.
- Resize to narrow viewport and confirm the new status strip wraps without covering the top module entries.

## 8.5 Context Propagation

- Select a section in the left chapter list. Confirm the status strip shows current section, status, weak point count when present, and next action.
- Confirm the selected section marker in the left list changes while the hierarchy and width remain stable.
- In 基础学习, confirm knowledge point tags render from section/context data and selecting one updates the active tag.
- Open 知识图谱. Confirm matching current section or active knowledge point nodes are visually emphasized when graph data contains them.
- Open 思维导图 and 课程PPT. Confirm each module shows the current section anchor hint while preserving its original controls.
- Open 练习与考试. Confirm current section and active/weak knowledge points are selected into the practice scope.
- Submit practice with wrong knowledge points. Confirm the status strip next action changes toward remedial resources.
- Open 资源推送. Confirm resource keyword context includes course, chapter, section, and active knowledge point; remedial resources are listed first when weak points exist.
- Click a resource, then mark it as reviewed or completed. Confirm the status strip can update from resource events.
- Use right assistant shortcuts and manual input. Confirm requests include courseId, chapterId, sectionId, activeModule, knowledgePoint, and triggerSource in the request payload.

## Fallback

- Block or return an error from `/api/learning-workspace/context`.
- Confirm the workspace still renders from local course/chapter/section props, modules remain usable, and the status strip shows local fallback state.
