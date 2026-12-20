(() => {
    // 1. Publish the browser's timezone so the server can interpret
    //    datetime-local values (which carry no zone) correctly.
    const timeZoneField = document.getElementById("timeZone");
    if (timeZoneField) {
        timeZoneField.value = Intl.DateTimeFormat().resolvedOptions().timeZone;
    }

    // 2. Convert existing UTC ISO deadlines into the input's local wall-clock
    //    value. Guarded so a submitted value (failed POST) isn't overwritten.
    document.querySelectorAll('input[type="datetime-local"][data-iso]').forEach((el) => {
        const iso = el.getAttribute("data-iso");
        if (!iso) return;          // no existing deadline
        if (el.value) return;      // user already submitted a value — keep it
        const d = new Date(iso);
        if (Number.isNaN(d.getTime())) return;
        const pad = (n) => String(n).padStart(2, "0");
        el.value = `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
                 + `T${pad(d.getHours())}:${pad(d.getMinutes())}`;
    });

    // 3. Render <time datetime="..."> elements in the browser's local timezone.
    const formatter = new Intl.DateTimeFormat(undefined, {
        year: "numeric",
        month: "2-digit",
        day: "2-digit",
        hour: "2-digit",
        minute: "2-digit",
        hourCycle: "h23"
    });
    document.querySelectorAll("time.local-time").forEach((el) => {
        const date = new Date(el.dateTime);
        if (!Number.isNaN(date.getTime())) {
            el.textContent = formatter.format(date);
        }
    });
})();
