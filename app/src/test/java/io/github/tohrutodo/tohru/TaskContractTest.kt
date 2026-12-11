package io.github.tohrutodo.tohru

import io.github.tohrutodo.tohru.store.TaskStore
import io.github.tohrutodo.tohru.store.TaskStoreEvent
import io.github.tohrutodo.tohru.task.OrderFile
import io.github.tohrutodo.tohru.task.Task
import io.github.tohrutodo.tohru.task.TaskArchive
import io.github.tohrutodo.tohru.task.TaskConfig
import io.github.tohrutodo.tohru.task.TaskConfigFile
import io.github.tohrutodo.tohru.task.TaskContract
import io.github.tohrutodo.tohru.task.TaskFile
import io.github.tohrutodo.tohru.task.TaskLinks
import io.github.tohrutodo.tohru.task.TaskName
import io.github.tohrutodo.tohru.task.TaskOrder
import io.github.tohrutodo.tohru.task.TaskParser
import io.github.tohrutodo.tohru.task.TaskState
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.text.Normalizer

class TaskContractTest {
    @get:Rule val folder = TemporaryFolder()

    private val contractDir: File = File(
        System.getProperty("tohru.contract.dir")
            ?: error("tohru.contract.dir is not set"),
    )
    private val fixtures: File = File(contractDir, "fixtures/v1")
    private var caseIndex = 0

    @Test fun versionMatches() {
        val version = File(contractDir, "VERSION").readText().trim().toInt()
        assertEquals(TaskContract.VERSION, version)
    }

    @Test fun textCases() {
        val root = json(File(fixtures, "text_cases.json"))
        assertEquals(TaskContract.VERSION, root.getInt("contract"))
        titleCases(root.getJSONArray("title"))
        slugCases(root.getJSONArray("slug"))
        frontmatterCases(root.getJSONArray("frontmatter"))
        orderCases(root.getJSONArray("order"))
        configCases(root.getJSONArray("config"))
    }

    @Test fun repoCases() {
        val root = File(fixtures, "repos")
        root.listFiles().orEmpty().filter { it.isDirectory }.sortedBy { it.name }.forEach { case ->
            val tasksDir = folder.newFolder("repo-${caseIndex++}").resolve("tasks")
            File(case, "tasks").copyRecursively(tasksDir, overwrite = true)
            val expect = json(File(case, "expect.json"))
            assertEquals(TaskContract.VERSION, expect.getInt("contract"))
            val store = TaskStore(tasksDir)
            val events = mutableListOf<TaskStoreEvent>()
            runBlocking {
                val job = launch(Dispatchers.Unconfined, start = CoroutineStart.UNDISPATCHED) {
                    store.events.collect { events += it }
                }
                try {
                    store.refresh()
                } finally {
                    job.cancel()
                }
            }
            try {
                val actualTasks = store.tasks.value
                    .map { task ->
                        val path = TaskFile.relativePath(task)
                        TaskRow(
                            id = task.id,
                            title = task.title,
                            group = task.parsed.prefix,
                            topic = task.parsed.topic,
                            text = task.parsed.body,
                            created = task.created,
                            updated = task.updated,
                            done = task.done,
                            archived = task.archived,
                            body = task.body,
                            path = path,
                        )
                    }
                    .sortedWith { left, right -> TaskName.compareCodePoints(left.path, right.path) }
                val expectedTasks = expect.getJSONArray("tasks").objects().map { value ->
                    TaskRow(
                        id = value.getString("id"),
                        title = value.getString("title"),
                        group = value.nullableString("group"),
                        topic = value.nullableString("topic"),
                        text = value.getString("text"),
                        created = value.getLong("created"),
                        updated = value.getLong("updated"),
                        done = value.getBoolean("done"),
                        archived = value.getBoolean("archived"),
                        body = value.getString("body"),
                        path = value.getString("path"),
                    )
                }
                assertEquals("tasks in ${case.name}", expectedTasks, actualTasks)

                val invalid = events.filterIsInstance<TaskStoreEvent.InvalidFile>()
                    .map { it.fileName }
                    .sortedWith(TaskName::compareCodePoints)
                assertEquals("invalid in ${case.name}", expect.getJSONArray("invalid").strings(), invalid)

                val actualReadmes = store.readmes.value
                    .map { ReadmeRow(it.path, it.body) }
                    .sortedWith { left, right -> TaskName.compareCodePoints(left.path, right.path) }
                val expectedReadmes = expect.getJSONArray("readmes").objects()
                    .map { ReadmeRow(it.getString("path"), it.getString("body")) }
                assertEquals("readmes in ${case.name}", expectedReadmes, actualReadmes)

                assertEquals("order in ${case.name}", expect.getJSONObject("order").asOrder(), store.order.value)
                assertEquals("config in ${case.name}", expect.getJSONObject("config").asConfig(), store.config.value)
            } finally {
                TaskParser.configureInbox(setOf(TaskParser.INBOX))
            }
        }
    }

    @Test fun writeCases() {
        val root = json(File(fixtures, "write_cases.json"))
        assertEquals(TaskContract.VERSION, root.getInt("contract"))

        root.getJSONArray("serialize").objects().forEach { value ->
            val task = Task(
                id = value.getJSONObject("task").getString("id"),
                title = value.getJSONObject("task").getString("title"),
                created = value.getJSONObject("task").getLong("created"),
                updated = value.getJSONObject("task").getLong("updated"),
                body = value.getJSONObject("task").getString("body"),
            )
            assertEquals(value.getString("name"), value.getString("text"), TaskFile.serialize(task))
        }

        root.getJSONArray("order_serialize").objects().forEach { value ->
            assertEquals(
                value.getString("name"),
                value.getString("text"),
                OrderFile.serialize(value.getJSONObject("order").asOrder()),
            )
        }

        root.getJSONArray("config_serialize").objects().forEach { value ->
            assertEquals(
                value.getString("name"),
                value.getString("text"),
                TaskConfigFile.serialize(value.getJSONObject("config").asConfig()),
            )
        }

        root.getJSONArray("targets").objects().forEach { value ->
            assertEquals(
                value.getString("name"),
                value.getJSONArray("targets").strings(),
                TaskLinks.targets(value.getString("body")),
            )
        }

        root.getJSONArray("rewrite").objects().forEach { value ->
            assertEquals(
                value.getString("name"),
                value.getString("result"),
                TaskLinks.rewrite(
                    body = value.getString("body"),
                    oldLeaf = value.getString("oldLeaf"),
                    newPath = value.getString("newPath"),
                    sourcePath = value.getString("sourcePath"),
                    oldTitle = value.getString("oldTitle"),
                    newTitle = value.getString("newTitle"),
                ),
            )
        }

        root.getJSONArray("rebase").objects().forEach { value ->
            val paths = value.getJSONObject("pathByLeaf")
            val pathByLeaf = paths.keys().asSequence().associateWith(paths::getString)
            assertEquals(
                value.getString("name"),
                value.getString("result"),
                TaskLinks.rebase(
                    body = value.getString("body"),
                    sourcePath = value.getString("sourcePath"),
                    pathByLeaf = pathByLeaf,
                ),
            )
        }
    }

    @Test fun operationCases() {
        val root = File(fixtures, "operations")
        root.listFiles().orEmpty().filter { it.isDirectory }.sortedBy { it.name }.forEach { case ->
            val tasksDir = folder.newFolder("operation-${caseIndex++}").resolve("tasks")
            File(case, "before/tasks").copyRecursively(tasksDir, overwrite = true)
            val operation = json(File(case, "operation.json"))
            val clock = operation.optLong("now", 0L)
            val store = TaskStore(
                tasksDir = tasksDir,
                now = { if (clock == 0L) System.currentTimeMillis() else clock },
            )
            assertEquals(TaskContract.VERSION, operation.getInt("contract"))
            try {
                runBlocking {
                    store.refresh()
                    applyOperation(store, operation)
                    store.flushWrites()
                }
                assertEquals(case.name, fileTree(File(case, "after/tasks")), fileTree(tasksDir))
            } finally {
                TaskParser.configureInbox(setOf(TaskParser.INBOX))
            }
        }
    }

    private suspend fun applyOperation(store: TaskStore, operation: JSONObject) {
        when (operation.getString("type")) {
            "save" -> {
                val value = operation.getJSONObject("task")
                store.save(
                    Task(
                        id = value.getString("id"),
                        title = value.getString("title"),
                        created = value.getLong("created"),
                        updated = value.getLong("updated"),
                        body = value.getString("body"),
                        done = value.optBoolean("done", false),
                        archived = value.optBoolean("archived", false),
                    ),
                )
            }
            "set_done" -> store.setDone(
                operation.getJSONArray("ids").strings(),
                operation.getBoolean("done"),
            )
            "set_archived" -> store.setArchived(
                operation.getJSONArray("ids").strings(),
                operation.getBoolean("archived"),
            )
            "remove" -> store.removeAll(operation.getJSONArray("ids").strings())
            "save_readme" -> store.saveReadme(
                operation.getJSONArray("segments").strings(),
                operation.getString("body"),
            )
            "save_config" -> store.saveConfig(operation.getJSONObject("config").asConfig())
            else -> error("unknown operation ${operation.getString("type")}")
        }
    }

    @Test fun ensureConfigMigratesLegacyValues() {
        val tasksDir = folder.newFolder("ensure-legacy").resolve("tasks")
        val store = TaskStore(
            tasksDir = tasksDir,
            legacyConfig = TaskConfig(setOf("todo"), setOf("memo")),
        )
        try {
            runBlocking { store.ensureConfig() }
            val file = File(tasksDir, TaskConfigFile.NAME)
            assertEquals(
                TaskConfig(setOf("inbox", "todo"), setOf("memo")),
                TaskConfigFile.parse(file.readText()),
            )
            assertEquals(setOf("inbox", "todo"), store.config.value.inboxPrefixes)
        } finally {
            TaskParser.configureInbox(setOf(TaskParser.INBOX))
        }
    }

    @Test fun ensureConfigKeepsExistingFile() {
        val tasksDir = folder.newFolder("ensure-existing").resolve("tasks")
        val existing = TaskConfig(setOf("inbox", "keep"), setOf("note"))
        File(tasksDir, TaskConfigFile.NAME).writeText(TaskConfigFile.serialize(existing))
        val store = TaskStore(
            tasksDir = tasksDir,
            legacyConfig = TaskConfig(setOf("todo"), setOf("memo")),
        )
        try {
            runBlocking { store.ensureConfig() }
            assertEquals(existing, store.config.value)
        } finally {
            TaskParser.configureInbox(setOf(TaskParser.INBOX))
        }
    }

    @Test fun importAdoptsConfigForEmptyRepo() {
        val source = folder.newFolder("import-source").resolve("tasks")
        File(source, TaskConfigFile.NAME).writeText(
            TaskConfigFile.serialize(TaskConfig(setOf("inbox", "todo"), setOf("note"))),
        )
        File(source, "1-0001_todo_x.md").writeText(
            TaskFile.serialize(Task(id = "1-0001", title = "todo: x")),
        )
        val zip = File(folder.root, "archive.zip")
        TaskArchive.export(source, zip)
        val target = folder.newFolder("import-target").resolve("tasks")
        val store = TaskStore(target)
        try {
            runBlocking { store.importArchive(zip, TaskArchive.MergeMode.OVERWRITE) }
            assertEquals(setOf("inbox", "todo"), store.config.value.inboxPrefixes)
            assertEquals("1-0001_todo_x.md", TaskFile.relativePath(store.tasks.value.single()))
        } finally {
            TaskParser.configureInbox(setOf(TaskParser.INBOX))
        }
    }

    @Test fun nonNfcFileNameIsInvalid() {        val tasksDir = folder.newFolder("nfd").resolve("tasks")
        val name = Normalizer.normalize("1-0001_nhóm_công_việc.md", Normalizer.Form.NFD)
        File(tasksDir, name).writeText(
            "---\nid: 1-0001\ntitle: Nhóm Công Việc\ncreated: 1\nupdated: 1\n---\n",
        )
        val store = TaskStore(tasksDir)
        val events = mutableListOf<TaskStoreEvent>()
        runBlocking {
            val job = launch(Dispatchers.Unconfined, start = CoroutineStart.UNDISPATCHED) {
                store.events.collect { events += it }
            }
            try {
                store.refresh()
            } finally {
                job.cancel()
            }
        }
        assertTrue(store.tasks.value.isEmpty())
        assertEquals(
            listOf("1-0001_nhóm_công_việc.md"),
            events.filterIsInstance<TaskStoreEvent.InvalidFile>().map { it.fileName },
        )
    }

    private fun titleCases(cases: JSONArray) {
        cases.objects().forEach { value ->
            TaskParser.configureInbox(value.getJSONArray("inboxPrefixes").strings().toSet())
            val parsed = TaskParser.parse(value.getString("title"))
            assertEquals(value.getString("name"), value.nullableString("group"), parsed.prefix)
            assertEquals(value.getString("name"), value.nullableString("topic"), parsed.topic)
            assertEquals(value.getString("name"), value.getString("text"), parsed.body)
        }
        TaskParser.configureInbox(setOf(TaskParser.INBOX))
    }

    private fun slugCases(cases: JSONArray) {
        cases.objects().forEach { value ->
            assertEquals(value.getString("name"), value.getString("slug"), TaskName.slug(value.getString("input")))
        }
    }

    private fun frontmatterCases(cases: JSONArray) {
        cases.objects().forEach { value ->
            val state = value.getJSONObject("state")
            val task = TaskFile.deserialize(
                value.getString("text"),
                TaskState(
                    done = state.getBoolean("done"),
                    archived = state.getBoolean("archived"),
                ),
            )
            if (value.isNull("parsed")) {
                assertNull(value.getString("name"), task)
                return@forEach
            }
            val parsed = value.getJSONObject("parsed")
            assertEquals(value.getString("name"), parsed.getString("id"), task?.id)
            assertEquals(value.getString("name"), parsed.getString("title"), task?.title)
            assertEquals(value.getString("name"), parsed.getLong("created"), task?.created)
            assertEquals(value.getString("name"), parsed.getLong("updated"), task?.updated)
            assertEquals(value.getString("name"), parsed.getString("body"), task?.body)
        }
    }

    private fun orderCases(cases: JSONArray) {
        cases.objects().forEach { value ->
            assertEquals(
                value.getString("name"),
                value.getJSONObject("order").asOrder(),
                OrderFile.parse(value.getString("text")),
            )
        }
    }

    private fun configCases(cases: JSONArray) {
        cases.objects().forEach { value ->
            assertEquals(
                value.getString("name"),
                value.getJSONObject("config").asConfig(),
                TaskConfigFile.parse(value.getString("text")),
            )
        }
    }

    private fun json(file: File): JSONObject = JSONObject(file.readText())

    private fun JSONArray.objects(): List<JSONObject> =
        (0 until length()).map { getJSONObject(it) }

    private fun JSONArray.strings(): List<String> =
        (0 until length()).map { getString(it) }

    private fun JSONObject.nullableString(key: String): String? =
        if (isNull(key)) null else getString(key)

    private fun JSONObject.asOrder(): TaskOrder = TaskOrder(
        groups = getJSONArray("groups").strings(),
        children = getJSONObject("children").asStringLists(),
        tasks = getJSONObject("tasks").asStringLists(),
    )

    private fun JSONObject.asStringLists(): Map<String, List<String>> =
        keys().asSequence().associateWith { getJSONArray(it).strings() }

    private fun JSONObject.asConfig(): TaskConfig = TaskConfig(
        inboxPrefixes = getJSONArray("inboxPrefixes").strings().toSet(),
        notePrefixes = getJSONArray("notePrefixes").strings().toSet(),
    )

    private fun fileTree(root: File): Map<String, String> =
        root.walkTopDown()
            .filter { it.isFile }
            .associate { it.relativeTo(root).invariantSeparatorsPath to it.readText() }

    private fun File.resolve(name: String): File {
        fun ensure() {
            if (!isDirectory) mkdirs()
        }
        ensure()
        return File(this, name).also { if (!it.isDirectory) it.mkdirs() }
    }

    private data class TaskRow(
        val id: String,
        val title: String,
        val group: String?,
        val topic: String?,
        val text: String,
        val created: Long,
        val updated: Long,
        val done: Boolean,
        val archived: Boolean,
        val body: String,
        val path: String,
    )

    private data class ReadmeRow(val path: String, val body: String)
}
