'use strict';
// Newman runs in-process: secrets never appear in command-line arguments or reports.
const fs = require('node:fs');
const path = require('node:path');
const crypto = require('node:crypto');
const newman = require('newman');
const collection = require('./E-Shop.postman_collection.json');
const template = require('./local.postman_environment.json');
const suite = process.argv[2] || 'all';
if (!['all', 'functional', 'security'].includes(suite)) {
    console.error('Suite invalida. Usa all, functional o security.'); process.exit(2);
}
const reports = path.join(__dirname, 'reports');
fs.mkdirSync(reports, { recursive: true });
const report = ext => path.join(reports, `${suite}.${ext}`);
// Remove old output so a failed configuration cannot publish stale results.
for (const ext of ['xml', 'html']) fs.rmSync(report(ext), { force: true });
const vars = Object.fromEntries(template.values.map(v => [v.key, v.value]));
const failConfig = msg => { console.error(msg); process.exit(2); };
const base = process.env.ESHOP_BASE_URL || vars.base_url;
let url;
try { url = new URL(base); } catch { failConfig('ESHOP_BASE_URL invalida.'); }
if (!['http:', 'https:'].includes(url.protocol) || !['localhost', '127.0.0.1', '[::1]'].includes(url.hostname) || url.username || url.password || url.search || url.hash || !/^\/api\/?$/.test(url.pathname)) {
    failConfig('Solo se permite la API local autorizada: http://localhost:8080/api (o puerto local equivalente).');
}
vars.base_url = base.replace(/\/$/, '');
vars.max_ms = String(process.env.ESHOP_MAX_MS || vars.max_ms);
if (!/^\d+$/.test(vars.max_ms) || Number(vars.max_ms) < 1 || Number(vars.max_ms) > 60000) failConfig('ESHOP_MAX_MS debe ser un entero entre 1 y 60000.');
if (suite !== 'security') {
    for (const role of ['customer', 'manager', 'employee']) {
        const key = `ESHOP_${role.toUpperCase()}_PASSWORD`;
        if (!process.env[key]) failConfig(`Falta variable ${key}. Usa run-tests.ps1 o run-tests.sh.`);
        vars[`${role}_password`] = process.env[key];
    }
}
vars.run_id = crypto.randomUUID().replace(/-/g, '');
vars.fresh_password = crypto.randomBytes(24).toString('base64url');
vars.fresh_email = `api-${vars.run_id}@example.test`;
vars.security_email = `security-${vars.run_id}@example.test`;
vars.product_id = `API-${vars.run_id}`;
const environment = { name: template.name, values: Object.entries(vars).map(([key, value]) => ({ key, value, enabled: true })) };
const folder = suite === 'functional' ? 'Funcional' : suite === 'security' ? 'Seguridad' : undefined;
const count = items => items.reduce((n, i) => n + (i.item ? count(i.item) : 1), 0);
const selected = folder ? collection.item.filter(i => i.name === folder) : collection.item;
const expected = count(selected);
const expectedAssertions = new Map();
function index(items) {
    for (const i of items) {
        if (i.item) index(i.item);
        else expectedAssertions.set(i.name, 1 + (i.event || []).filter(e => e.listen === 'test').flatMap(e => e.script.exec).filter(l => /pm\.test\(/.test(l)).length);
    }
}
index(selected);
const esc = value => String(value ?? '').replace(/[&<>"']/g, c => ({ '&':'&amp;', '<':'&lt;', '>':'&gt;', '"':'&quot;', "'":'&#39;' }[c])).replace(/[\u0000-\u0008\u000b\u000c\u000e-\u001f]/g, '');
// Only static case names, numeric codes/times and pass/fail are serialized. Never export raw Newman summary.
newman.run({collection, environment, ...(folder ? {folder} : {}), reporters: [], iterationCount: 1, ignoreRedirects: true, timeoutRequest: Math.max(15000, Number(vars.max_ms)+5000), timeoutScript: 10000, timeout: 240000}, (err, summary) => {
    const run = summary?.run;
    const rows = [];
    const cases = [];
    for (const e of run?.executions || []) {
        const name = e.item?.name || 'Solicitud';
        const ms = Number(e.response?.responseTime || 0);
        const code = e.response?.code ?? 'SIN RESPUESTA';
        const assertions = e.assertions || [];
        const failed = assertions.filter(a => a.error || a.skipped).length;
        const executionError = Boolean(e.requestError || !e.response || assertions.length !== expectedAssertions.get(name));
        rows.push({ name, code, ms, assertions: assertions.length, failed, executionError });
        for (const a of assertions) cases.push({name:`${name} - ${a.assertion}`, failed: Boolean(a.error || a.skipped), ms: 0});
        if (executionError) cases.push({name:`${name} - Ejecucion HTTP`, failed: true, ms});
        console.log(`${failed || executionError ? 'FAIL' : 'PASS'} ${name} | HTTP ${code} | ${ms} ms | ${assertions.length-failed}/${assertions.length}`);
    }
    const failures = run?.failures?.length || 0;
    if (err || !run || rows.length !== expected) cases.push({name:'Ejecucion completa de solicitudes', failed:true, ms:0});
    // Failures outside assertion callbacks (script errors etc.) must not be silently lost.
    const reported = cases.filter(c => c.failed).length;
    if (failures > reported) cases.push({name:'Errores adicionales de Newman', failed:true, ms:0});
    const failedCases = cases.filter(c => c.failed).length;
    const elapsed = rows.reduce((n, r) => n+r.ms, 0);
    const xml = `<?xml version="1.0" encoding="UTF-8"?>\n<testsuite name="E-Shop API ${suite}" tests="${cases.length}" failures="${failedCases}" errors="0" skipped="0" time="${(elapsed/1000).toFixed(3)}">\n${cases.map(c => `  <testcase classname="E-Shop.API.${suite}" name="${esc(c.name)}" time="${(c.ms/1000).toFixed(3)}">${c.failed ? '<failure message="Validacion fallida">Consultar nombre del caso y codigo HTTP en el reporte HTML. Datos sensibles omitidos.</failure>' : ''}</testcase>`).join('\n')}\n</testsuite>\n`;
    fs.writeFileSync(report('xml'), xml);
    const html = `<!doctype html><html lang="es"><meta charset="utf-8"><title>E-Shop API ${suite}</title><style>body{font:15px system-ui;margin:2rem;color:#192537}table{border-collapse:collapse;width:100%;margin-top:1rem}th,td{border:1px solid #dce2e8;padding:8px;text-align:left}th{background:#edf2f7}.bad{background:#ffe8e8}.ok{background:#e8f5ed}small{color:#526071}</style><h1>E-Shop | API tests (${suite})</h1><p>${esc(new Date().toISOString())} · Umbral ${esc(vars.max_ms)} ms por solicitud</p><p><b>${rows.length}/${expected}</b> solicitudes · <b>${cases.length}</b> verificaciones · <b>${failedCases}</b> fallos · ${elapsed} ms acumulados</p><table><thead><tr><th>Solicitud</th><th>HTTP</th><th>ms</th><th>Assertions</th><th>Resultado</th></tr></thead><tbody>${rows.map(r=>`<tr class="${r.failed||r.executionError?'bad':'ok'}"><td>${esc(r.name)}</td><td>${esc(r.code)}</td><td>${r.ms}</td><td>${r.assertions-r.failed}/${r.assertions}</td><td>${r.failed||r.executionError?'FAIL':'PASS'}</td></tr>`).join('')}</tbody></table><h2>Verificaciones fallidas</h2><ul>${cases.filter(c=>c.failed).map(c=>`<li>${esc(c.name)}</li>`).join('') || '<li>Ninguna</li>'}</ul><p><small>Reporte minimizado: sin credenciales, JWT, cabeceras, URL resueltas ni cuerpos HTTP.</small></p></html>`;
    fs.writeFileSync(report('html'), html);
    console.log(`Solicitudes: ${rows.length}/${expected}; verificaciones: ${cases.length}; fallos: ${failedCases}; fallos Newman: ${failures}`);
    console.log(`Reportes: reports/${suite}.xml y reports/${suite}.html`);
    process.exitCode = err || !run || failures || failedCases || rows.length !== expected ? 1 : 0;
});
