package dev.pinkday;

import java.util.ArrayList;
import java.util.List;

import org.teavm.jso.JSBody;
import org.teavm.jso.JSObject;
import org.teavm.jso.browser.Window;
import org.teavm.jso.dom.events.Event;
import org.teavm.jso.dom.events.EventListener;
import org.teavm.jso.dom.html.HTMLDocument;
import org.teavm.jso.dom.html.HTMLElement;

public final class PinkDayApp {
    private static final String STORAGE_PREFIX = "pink-day-java-v1:";
    private static final List<Task> tasks = new ArrayList<>();
    private static String activeTaskId = "schedule";

    private PinkDayApp() {
    }

    public static void main(String[] args) {
        loadTasks();
        createIntroHearts();
        setToday();
        highlightCurrentWeekday();
        renderTasks();
        schedule(2500, () -> addClass("#intro", "finished"));
        schedule(2900, () -> remove("#intro"));

        onClick("#loginButton", event -> login());
        onClick("#addTaskButton", event -> openTaskDialog());
        onClick("#closeTaskDialog", event -> closeDialog("#taskDialog"));
        onClick("#confirmAddTask", event -> addTask());
        onClick("#saveNoteButton", event -> saveNote());
        onInput("#noteTitle", event -> markUnsaved());
        onInput("#noteContent", event -> markUnsaved());
        onClick("#deleteTaskButton", event -> deleteActiveTask());
    }

    private static void login() {
        String username = value("#username").trim();
        String password = value("#password");
        if (!"zzt".equals(username) || !"1215".equals(password)) {
            text("#loginMessage", "再想想 不着急");
            shake("#loginForm");
            return;
        }

        text("#loginMessage", "");
        addClass("#ponyReveal", "visible");
        attribute("#ponyReveal", "aria-hidden", "false");
        paintPony();
        schedule(1500, PinkDayApp::showApp);
    }

    private static void showApp() {
        hidden("#loginStage", true);
        hidden("#appShell", false);
        schedule(16, () -> addClass("#appShell", "ready"));
    }

    private static void openTaskDialog() {
        setValue("#newTaskName", "");
        showModal("#taskDialog");
        schedule(50, () -> focus("#newTaskName"));
    }

    private static void addTask() {
        String name = value("#newTaskName").trim();
        if (name.isEmpty()) {
            focus("#newTaskName");
            return;
        }
        String id = "task-" + nowText();
        tasks.add(new Task(id, name, "", ""));
        persistTasks();
        renderTasks();
        closeDialog("#taskDialog");
        selectTask(id);
    }

    private static void saveNote() {
        Task task = findTask(activeTaskId);
        if (task == null) {
            return;
        }
        task.title = value("#noteTitle").trim();
        task.content = value("#noteContent");
        persistTasks();
        text("#saveState", "已保存");
        addClass("#saveState", "saved");
        schedule(1200, () -> text("#saveState", "已存储在此设备"));
    }

    private static void markUnsaved() {
        text("#saveState", "有未保存的更改");
        removeClass("#saveState", "saved");
    }

    private static void deleteActiveTask() {
        if ("daily".equals(activeTaskId)) {
            Task daily = findTask("daily");
            daily.title = "";
            daily.content = "";
        } else {
            tasks.removeIf(task -> task.id.equals(activeTaskId));
        }
        persistTasks();
        renderTasks();
        selectTask("schedule");
    }

    private static void renderTasks() {
        StringBuilder html = new StringBuilder();
        html.append(taskButton("schedule", "课程表", 1));
        for (int index = 0; index < tasks.size(); index++) {
            Task task = tasks.get(index);
            html.append(taskButton(task.id, task.name, index + 2));
        }
        setHtml("#taskList", html.toString());
        bindTaskClick("schedule", () -> selectTask("schedule"));
        for (Task task : tasks) {
            bindTaskClick(task.id, () -> selectTask(task.id));
        }
    }

    private static String taskButton(String id, String name, int number) {
        String active = id.equals(activeTaskId) ? " active" : "";
        return "<button class=\"task-item" + active + "\" type=\"button\" data-task-id=\"" + escape(id)
                + "\"><span class=\"task-number\">" + (number < 10 ? "0" : "") + number
                + "</span><span class=\"task-label\">" + escape(name) + "</span></button>";
    }

    private static void selectTask(String id) {
        activeTaskId = id;
        renderTasks();
        boolean scheduleSelected = "schedule".equals(id);
        hidden("#scheduleView", !scheduleSelected);
        hidden("#notesView", scheduleSelected);
        if (!scheduleSelected) {
            Task task = findTask(id);
            if (task == null) {
                return;
            }
            text("#noteViewTitle", task.name);
            setValue("#noteTitle", task.title);
            setValue("#noteContent", task.content);
            boolean hasSavedContent = !task.title.isEmpty() || !task.content.isEmpty();
            text("#saveState", hasSavedContent ? "已存储在此设备" : "尚未保存");
            toggleClass("#saveState", "saved", hasSavedContent);
            text("#deleteTaskButton", "daily".equals(id) ? "清空内容" : "删除任务");
        }
        scrollContentOnMobile();
    }

    private static Task findTask(String id) {
        for (Task task : tasks) {
            if (task.id.equals(id)) {
                return task;
            }
        }
        return null;
    }

    private static void loadTasks() {
        String ids = storageGet(STORAGE_PREFIX + "ids");
        if (ids != null && !ids.isEmpty()) {
            for (String id : ids.split("\\n")) {
                String name = storageGet(STORAGE_PREFIX + id + ":name");
                if (name != null) {
                    tasks.add(new Task(id, name, valueOrEmpty(storageGet(STORAGE_PREFIX + id + ":title")),
                            valueOrEmpty(storageGet(STORAGE_PREFIX + id + ":content"))));
                }
            }
        }
        if (findTask("daily") == null) {
            tasks.add(0, new Task("daily", "每日事项", "", ""));
        }
    }

    private static void persistTasks() {
        StringBuilder ids = new StringBuilder();
        for (Task task : tasks) {
            if (ids.length() > 0) {
                ids.append('\n');
            }
            ids.append(task.id);
            storageSet(STORAGE_PREFIX + task.id + ":name", task.name);
            storageSet(STORAGE_PREFIX + task.id + ":title", task.title);
            storageSet(STORAGE_PREFIX + task.id + ":content", task.content);
        }
        storageSet(STORAGE_PREFIX + "ids", ids.toString());
    }

    private static String valueOrEmpty(String value) {
        return value == null ? "" : value;
    }

    private static String escape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }

    private static void highlightCurrentWeekday() {
        int weekday = currentWeekday();
        if (weekday >= 1 && weekday <= 5) {
            addWeekdayHighlight(weekday);
        }
    }

    private static final class Task {
        private final String id;
        private final String name;
        private String title;
        private String content;

        private Task(String id, String name, String title, String content) {
            this.id = id;
            this.name = name;
            this.title = title;
            this.content = content;
        }
    }

    private interface EventCallback extends EventListener<Event> {
    }

    private interface Callback {
        void run();
    }

    private static void onClick(String selector, EventCallback callback) {
        element(selector).addEventListener("click", callback);
    }

    private static void onInput(String selector, EventCallback callback) {
        element(selector).addEventListener("input", callback);
    }

    private static void bindTaskClick(String id, Callback callback) {
        element("[data-task-id=\"" + id + "\"]").addEventListener("click", event -> callback.run());
    }

    private static HTMLElement element(String selector) {
        return HTMLDocument.current().querySelector(selector);
    }

    @JSBody(params = "selector", script = "return document.querySelector(selector).value;")
    private static native String value(String selector);

    @JSBody(params = { "selector", "value" }, script = "document.querySelector(selector).value = value;")
    private static native void setValue(String selector, String value);

    @JSBody(params = { "selector", "value" }, script = "document.querySelector(selector).textContent = value;")
    private static native void text(String selector, String value);

    @JSBody(params = { "selector", "value" }, script = "document.querySelector(selector).innerHTML = value;")
    private static native void setHtml(String selector, String value);

    @JSBody(params = { "selector", "value" }, script = "document.querySelector(selector).hidden = value;")
    private static native void hidden(String selector, boolean value);

    @JSBody(params = { "selector", "name" }, script = "document.querySelector(selector).classList.add(name);")
    private static native void addClass(String selector, String name);

    @JSBody(params = { "selector", "name" }, script = "var e=document.querySelector(selector); if(e)e.classList.remove(name);")
    private static native void removeClass(String selector, String name);

    @JSBody(params = { "selector", "name", "force" }, script = "document.querySelector(selector).classList.toggle(name, force);")
    private static native void toggleClass(String selector, String name, boolean force);

    @JSBody(params = { "selector", "name", "value" }, script = "document.querySelector(selector).setAttribute(name, value);")
    private static native void attribute(String selector, String name, String value);

    @JSBody(params = "selector", script = "var e=document.querySelector(selector); if(e)e.remove();")
    private static native void remove(String selector);

    @JSBody(params = "selector", script = "document.querySelector(selector).focus();")
    private static native void focus(String selector);

    @JSBody(params = "selector", script = "document.querySelector(selector).showModal();")
    private static native void showModal(String selector);

    @JSBody(params = "selector", script = "document.querySelector(selector).close();")
    private static native void closeDialog(String selector);

    private static void schedule(int delay, Callback callback) {
        Window.setTimeout(callback::run, delay);
    }

    @JSBody(script = "return String(Date.now());")
    private static native String nowText();

    @JSBody(params = "key", script = "return localStorage.getItem(key);")
    private static native String storageGet(String key);

    @JSBody(params = { "key", "value" }, script = "localStorage.setItem(key, value);")
    private static native void storageSet(String key, String value);

    @JSBody(params = "selector", script = "document.querySelector(selector).animate([{transform:'translateX(0)'},{transform:'translateX(-7px)'},{transform:'translateX(7px)'},{transform:'translateX(0)'}],{duration:300});")
    private static native void shake(String selector);

    @JSBody(script = "const total=innerWidth<600?38:72,intro=document.querySelector('#intro');for(let i=0;i<total;i++){const h=document.createElement('span');h.className='heart';h.textContent='♥';h.style.top=(-20+Math.random()*70)+'vh';h.style.left=(-35+Math.random()*40)+'vw';h.style.fontSize=(12+Math.random()*34)+'px';h.style.opacity=.35+Math.random()*.65;h.style.animationDelay=Math.random()*.45+'s';h.style.animationDuration=(1.85+Math.random()*.55)+'s';intro.appendChild(h);}")
    private static native void createIntroHearts();

    @JSBody(script = "document.querySelector('#todayChip').textContent=new Intl.DateTimeFormat('zh-CN',{month:'long',day:'numeric',weekday:'short'}).format(new Date());")
    private static native void setToday();

    @JSBody(script = "return new Date().getDay();")
    private static native int currentWeekday();

    @JSBody(params = "weekday", script = "const grid=document.querySelector('.schedule-grid'),heads=grid.querySelectorAll('.day-head');if(!heads[weekday-1])return;const marker=document.createElement('div');marker.className='today-column today-column-'+weekday;marker.setAttribute('aria-hidden','true');grid.appendChild(marker);heads[weekday-1].classList.add('today-day');heads[weekday-1].insertAdjacentHTML('beforeend','<em>今天</em>');")
    private static native void addWeekdayHighlight(int weekday);

    @JSBody(script = "if(innerWidth<761)document.querySelector('#contentPanel').scrollIntoView({behavior:'smooth',block:'start'});")
    private static native void scrollContentOnMobile();

    @JSBody(script = "const c=document.querySelector('#ponyCanvas'),x=c.getContext('2d'),m=document.createElement('canvas');m.width=c.width;m.height=c.height;const q=m.getContext('2d'),im=new Image();im.src='assets/pinkie-pie.webp';im.onload=()=>{const p=[];for(let r=18;r<c.height;r+=24){const a=[];for(let z=-20;z<=c.width+20;z+=8)a.push({x:z,y:r+Math.sin(z/22)*7});p.push(...((Math.floor(r/24)%2)?a.reverse():a));}let n=0;function f(){q.lineCap='round';q.lineJoin='round';q.strokeStyle='#fff';q.lineWidth=34;q.beginPath();const e=Math.min(n+24,p.length);for(let i=n;i<e;i++)i===n?q.moveTo(p[i].x,p[i].y):q.lineTo(p[i].x,p[i].y);q.stroke();n=e;x.clearRect(0,0,c.width,c.height);x.drawImage(m,0,0);x.globalCompositeOperation='source-in';x.drawImage(im,0,0,c.width,c.height);x.globalCompositeOperation='source-over';if(n<p.length)requestAnimationFrame(f);}f();};")
    private static native void paintPony();
}
