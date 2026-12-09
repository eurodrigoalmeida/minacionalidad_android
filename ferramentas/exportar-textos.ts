// Gera app/src/main/assets/textos.json a partir dos textos do site (i18n.ts + textos.ts).
// Uso (com o repositório do site ao lado):  npx -y tsx ferramentas/exportar-textos.ts ../minacionalidad > app/src/main/assets/textos.json
const site = process.argv[2] || '../minacionalidad';
const { DIC } = await import(`${site}/web/src/i18n.ts`);
const { TX } = await import(`${site}/web/src/textos.ts`);
const out: Record<string, Record<string, string>> = {};
for (const l of ['pt', 'en', 'es']) out[l] = { ...DIC[l], ...Object.fromEntries(Object.entries(TX[l]).map(([k, v]) => ['tx_' + k, v as string])) };
console.log(JSON.stringify(out, null, 1));
