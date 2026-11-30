// ESLint configuration for the Smart Clinic frontend (app/src/main/resources/static/js).
// Uses ESLint's recommended rules. The frontend mixes two kinds of scripts:
//   - classic scripts (render.js, util.js, header.js, footer.js) that define shared global functions;
//   - ES modules (everything else) that call those globals and the handlers modals.js expects on window.
import js from "@eslint/js";
import globals from "globals";

const classicScripts = [
  "app/src/main/resources/static/js/render.js",
  "app/src/main/resources/static/js/util.js",
  "app/src/main/resources/static/js/components/header.js",
  "app/src/main/resources/static/js/components/footer.js",
];

// Functions defined by the classic scripts or assigned to window, used across files.
const sharedGlobals = {
  selectRole: "readonly",
  renderContent: "readonly",
  setRole: "readonly",
  getRole: "readonly",
  clearRole: "readonly",
  logout: "readonly",
  logoutPatient: "readonly",
  signupPatient: "readonly",
  loginPatient: "readonly",
  adminAddDoctor: "readonly",
  adminLoginHandler: "readonly",
  doctorLoginHandler: "readonly",
};

export default [
  js.configs.recommended,
  {
    files: ["app/src/main/resources/static/js/**/*.js"],
    languageOptions: {
      ecmaVersion: 2022,
      sourceType: "module",
      globals: { ...globals.browser, ...sharedGlobals },
    },
  },
  {
    files: classicScripts,
    languageOptions: { sourceType: "script" },
    rules: {
      // Top-level functions here are meant to be used by other files, so don't report them as unused.
      "no-unused-vars": ["error", { vars: "local" }],
      // These files define the shared globals themselves.
      "no-redeclare": "off",
    },
  },
];
