import next from "eslint-config-next";

/** @type {import('eslint').Linter.Config[]} */
const config = [
  ...next,
  { ignores: ["node_modules/**", ".next/**", "hell_yeah_stuff_mod/**", "out/**", "build/**"] },
];

export default config;
