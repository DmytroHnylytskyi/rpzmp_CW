const fs = require("fs");
const path = require("path");

const dir = __dirname;
const keys = [
  "component-diagram",
  "sequence-cooking",
  "class-models",
  "class-architecture",
  "navigation-diagram",
  "er-local-db",
  "data-sync-flow",
  "server-architecture",
  "er-server-db"
];

const diagrams = {};
for (const key of keys) {
  diagrams[key] = fs.readFileSync(path.join(dir, `${key}.mmd`), "utf8");
}

const html = `<!doctype html>
<html lang="uk">
<head>
<meta charset="utf-8">
<title>Діаграми проєкту Рецептарій</title>
<script src="https://cdn.jsdelivr.net/npm/mermaid@11/dist/mermaid.min.js"></script>
<style>
  html, body { margin: 0; padding: 0; background: #ffffff; overflow: hidden; }
  body { display: flex; justify-content: center; align-items: flex-start;
         padding: 24px; box-sizing: border-box; }
  #c { width: 100%; }
  .mermaid { display: flex; justify-content: center; }
  svg { max-width: 100%; height: auto; }
</style>
</head>
<body>
<div id="c"></div>
<script>
  const diagrams = ${JSON.stringify(diagrams)};
  const key = new URLSearchParams(location.search).get("d") || "component-diagram";
  mermaid.initialize({
    startOnLoad: false,
    securityLevel: "loose",
    theme: "base",
    themeVariables: {
      fontFamily: "Times New Roman, serif",
      fontSize: "17px",
      primaryColor: "#F5ECE2",
      primaryBorderColor: "#7A5B3E",
      primaryTextColor: "#1F1812",
      lineColor: "#4A3D31",
      secondaryColor: "#EFE5DA",
      tertiaryColor: "#FAF6F0",
      actorBkg: "#F5ECE2",
      actorBorder: "#7A5B3E",
      actorTextColor: "#1F1812",
      signalColor: "#3D3024",
      labelBoxBkgColor: "#FAF6F0",
      labelBoxBorderColor: "#7A5B3E"
    },
    flowchart: { htmlLabels: true, curve: "basis" }
  });
  const pre = document.createElement("pre");
  pre.className = "mermaid";
  pre.textContent = diagrams[key];
  document.getElementById("c").appendChild(pre);
  mermaid.run().then(() => document.body.setAttribute("data-ready", "1"));
</script>
</body>
</html>`;

fs.writeFileSync(path.join(dir, "render.html"), html, "utf8");
console.log("render.html згенеровано успішно");
