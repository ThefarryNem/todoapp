document.addEventListener("DOMContentLoaded", () => {
    const fields = document.querySelectorAll(".auto-grow");

    function resize(field) {
        field.style.height = "auto";
        field.style.height = `${field.scrollHeight}px`;
    }

    fields.forEach((field) => {
        resize(field);
        field.addEventListener("input", () => resize(field));
    });
});
