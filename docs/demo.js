// The drawing at the top: its two buttons do what the real ones do on the car.
const stage = document.querySelector(".stage");
for (const [id, key] of [["demo-cluster", "cluster"], ["demo-full", "full"]]) {
  const button = document.getElementById(id);
  const press = () => {
    stage.dataset[key] = stage.dataset[key] === "on" ? "off" : "on";
    button.setAttribute("aria-pressed", String(stage.dataset[key] === "on"));
  };
  button.addEventListener("click", press);
  button.addEventListener("keydown", (e) => {
    if (e.key === "Enter" || e.key === " ") { e.preventDefault(); press(); }
  });
}
