'use strict';
const fs = require('node:fs');
const path = require('node:path');
const { spawnSync } = require('node:child_process');
const root = __dirname;
const reports = path.join(root, 'reports');
const backend = 'http://host.docker.internal:8080';
const frontend = 'http://host.docker.internal';
const local = 'http://127.0.0.1:8080/api';
const args = process.argv.slice(2);
const image = process.env.ESHOP_ZAP_IMAGE || 'ghcr.io/zaproxy/zaproxy:stable';
const flags = new Set(['--authorized-local','--authenticated']);
const methods = new Set(['get','post','put','patch','delete','head','options','trace']);

function policy(code, high) {
    if (![0,1,2].includes(code)) return 3;
    return code === 1 || high > 0 ? 1 : code === 2 ? 2 : 0;
}
function combined(codes) {
    return codes.includes(3) ? 3 : codes.includes(1) ? 1 : codes.includes(2) ? 2 : 0;
}
function safeSpec(spec, authenticated, email) {
    if (!spec.openapi?.startsWith('3.') || spec.info?.title !== 'E-Shop REST API' || !spec.paths) {
        throw new Error('El contrato no corresponde a E-Shop.');
    }
    function check(value, top = false) {
        if (!value || typeof value !== 'object') return;
        if (typeof value.$ref === 'string' && !value.$ref.startsWith('#/')) throw new Error('Referencia OpenAPI externa no permitida.');
        if (!top && Array.isArray(value.servers)) throw new Error('Servidor alternativo en OpenAPI no permitido.');
        if (value.callbacks || value.webhooks) throw new Error('Callbacks/webhooks no admitidos por este runner local.');
        Object.values(value).forEach(v => check(v));
    }
    check(spec, true);
    spec.servers = [{url: backend + '/api'}];
    if (authenticated) {
        const allowed = {'/cart':{}, '/order':{}, '/order/{id}':{id:2147483642}, '/profile/{email}':{email}, '/product':{}, '/product/{productId}':{productId:'B0001'}, '/category/{type}':{type:0}};
        const readOnly = {};
        for (const [p, examples] of Object.entries(allowed)) {
            const op = spec.paths[p]?.get;
            if (!op) throw new Error('Falta una operación GET prevista para análisis autenticado.');
            for (const param of op.parameters || []) {
                if (Object.hasOwn(examples,param.name)) param.example = examples[param.name];
            }
            readOnly[p] = {get:op};
        }
        spec.paths = readOnly;
    }
    const count = Object.values(spec.paths).reduce((n,p)=>n+Object.keys(p).filter(k=>methods.has(k)).length,0);
    if (!count) throw new Error('Contrato vacío.');
    return {spec,count};
}
function docker(command, env, quiet = false) {
    const r = spawnSync('docker', command, {env, encoding:'utf8', stdio: quiet ? 'ignore' : 'inherit', windowsHide:true});
    return Number.isInteger(r.status) ? r.status : 3;
}
function inspectImage() {
    const r = spawnSync('docker',['image','inspect',image,'--format','{{.Id}} {{json .RepoDigests}}'],{encoding:'utf8',windowsHide:true});
    if (r.status !== 0) throw new Error('Imagen ZAP ausente. Ejecuta docker pull antes.');
    const match = r.stdout.trim().match(/^(sha256:[a-f0-9]{64})\s+(.*)$/);
    if (!match) throw new Error('No se pudo determinar ID de imagen.');
    return {id:match[1],digests:JSON.parse(match[2]) || []};
}
async function request(url, options = {}) {
    return fetch(url,{...options,redirect:'error',signal:AbortSignal.timeout(15000)});
}
function summarize(name, code, origin) {
    const jsonFile = path.join(reports,name+'.json');
    const htmlFile = path.join(reports,name+'.html');
    if (![0,1,2].includes(code) || !fs.existsSync(jsonFile) || !fs.existsSync(htmlFile) || fs.statSync(htmlFile).size === 0) return {name,zapExit:code,exit:3,error:'Scan incompleto o sin reportes válidos'};
    try {
        const d = JSON.parse(fs.readFileSync(jsonFile,'utf8'));
        const sites = d.site;
        if (!Array.isArray(sites) || !sites.length || sites.some(s=>new URL(s['@name']).origin !== origin || !Array.isArray(s.alerts))) throw Error();
        const alerts = sites.flatMap(s=>s.alerts).map(a=>({id:String(a.alertRef || a.pluginid),name:String(a.name || a.alert),risk:Number(a.riskcode),confidence:Number(a.confidence),instances:Number(a.count)}));
        if (alerts.some(a=>![0,1,2,3].includes(a.risk))) throw Error();
        const counts = {high:0,medium:0,low:0,informational:0};
        for(const a of alerts) counts[['informational','low','medium','high'][a.risk]]++;
        return {name,zapVersion:d['@version'],zapExit:code,exit:policy(code,counts.high),counts,alerts};
    } catch { return {name,zapExit:code,exit:3,error:'JSON inválido o sitio fuera del alcance'}; }
}
async function main() {
    if (!args.includes('--authorized-local') || args.some(a=>!flags.has(a))) throw new Error('Usa --authorized-local solo sobre Docker local de pruebas desechable. Opcional: --authenticated.');
    if (!/^ghcr\.io\/zaproxy\/zaproxy:(stable|2\.17\.1)$/.test(image) && !/^ghcr\.io\/zaproxy\/zaproxy@sha256:[a-f0-9]{64}$/.test(image)) throw new Error('Imagen no permitida. Usa ZAP oficial.');
    fs.mkdirSync(reports,{recursive:true});
    const auth = args.includes('--authenticated');
    // Elimina resultados de la ejecución anterior, no las evidencias versionadas.
    for(const n of ['zap-api','zap-frontend','zap-api-auth']) for(const ext of ['json','html']) fs.rmSync(path.join(reports,n+'.'+ext),{force:true});
    for (const name of ['summary.json','summary.html']) fs.rmSync(path.join(reports,name),{force:true});
    for(const n of ['api-rules.conf','baseline-rules.conf']) fs.copyFileSync(path.join(root,n),path.join(reports,n));
    const pinned = inspectImage();
    const env = {...process.env};
    for(const key of Object.keys(env)) if(key.startsWith('ZAP_AUTH_HEADER')) delete env[key];
    // No se heredan credenciales de Newman en los contenedores.
    const base = ['run','--rm','-v',`${reports}:/zap/wrk/:rw`];
    if(process.platform === 'linux') base.push('--add-host','host.docker.internal:host-gateway');
    const run = (name, script, options, origin, authEnv) => {
        console.log(`\nEjecutando ${name}...`);
        const extra = authEnv ? ['-e','ZAP_AUTH_HEADER','-e','ZAP_AUTH_HEADER_VALUE','-e','ZAP_AUTH_HEADER_SITE'] : [];
        const code = docker([...base,...extra,pinned.id,script,...options,'-r',name+'.html','-J',name+'.json'],authEnv || env,!!authEnv);
        const summary = summarize(name,code,origin);
        console.log(JSON.stringify({name,zapExit:code,exit:summary.exit,counts:summary.counts,error:summary.error}));
        return summary;
    };
    const response = await request(local+'/v3/api-docs');
    if(!response.ok) throw new Error('OpenAPI local no disponible.');
    const original = await response.json();
    const home = await request('http://127.0.0.1');
    if(!home.ok) throw new Error('Frontend local no disponible.');
    const pub = safeSpec(structuredClone(original),false);
    fs.writeFileSync(path.join(reports,'openapi-local.json'),JSON.stringify(pub.spec));
    const apiOpts = ['-t','/zap/wrk/openapi-local.json','-f','openapi','-S','-c','api-rules.conf','-T','5'];
    const scans = [run('zap-api','zap-api-scan.py',apiOpts,backend),run('zap-frontend','zap-baseline.py',['-t',frontend,'-m','1','-c','baseline-rules.conf','-T','5'],frontend)];
    let authPreflight = false;
    if(auth) {
        try {
            const email = process.env.ESHOP_CUSTOMER_EMAIL || 'customer1@email.com';
            const password = process.env.ESHOP_CUSTOMER_PASSWORD;
            if(!password) throw Error();
            const login = await request(local+'/login',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({username:email,password})});
            if(!login.ok) throw Error();
            const user = await login.json();
            if(user.role !== 'ROLE_CUSTOMER' || typeof user.token !== 'string' || user.token.split('.').length!==3) throw Error();
            const authorization = 'Bearer '+user.token;
            const cart = await request(local+'/cart',{headers:{Authorization:authorization}});
            if(!cart.ok) throw Error();
            authPreflight = true;
            const privateSpec = safeSpec(structuredClone(original),true,email);
            fs.writeFileSync(path.join(reports,'openapi-auth.json'),JSON.stringify(privateSpec.spec));
            scans.push(run('zap-api-auth','zap-api-scan.py',['-t','/zap/wrk/openapi-auth.json','-f','openapi','-S','-c','api-rules.conf','-T','5'],backend,{...env,ZAP_AUTH_HEADER:'Authorization',ZAP_AUTH_HEADER_VALUE:authorization,ZAP_AUTH_HEADER_SITE:'host.docker.internal:8080'}));
        } catch { scans.push({name:'zap-api-auth',exit:3,error:'Falló preparación autenticada; revisa credenciales y disponibilidad locales.'}); }
    }
    const exit = combined(scans.map(s=>s.exit));
    const result = {date:new Date().toISOString(),image:pinned,mode:'passive',apiOperations:pub.count,authenticatedRequested:auth,authPreflight,scans,exit};
    fs.writeFileSync(path.join(reports,'summary.json'),JSON.stringify(result,null,2));
    const escape = v=>String(v ?? '').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
    const sections = scans.map(s=>`<h2>${escape(s.name)}</h2><p>ZAP ${escape(s.zapVersion)} | Código ZAP: ${escape(s.zapExit)} | Política: ${s.exit}</p><p>${escape(s.error || JSON.stringify(s.counts))}</p><table><tr><th>Regla</th><th>Alerta</th><th>Riesgo</th><th>Instancias</th></tr>${(s.alerts||[]).map(a=>`<tr><td>${escape(a.id)}</td><td>${escape(a.name)}</td><td>${['Informativo','Bajo','Medio','Alto'][a.risk]}</td><td>${escape(a.instances)}</td></tr>`).join('')}</table>`).join('');
    fs.writeFileSync(path.join(reports,'summary.html'),`<!doctype html><html lang="es"><meta charset="utf-8"><title>E-Shop | ZAP</title><style>body{font:16px system-ui;margin:2rem;color:#172437}table{border-collapse:collapse;width:100%}td,th{border:1px solid #ccd3dd;padding:8px;text-align:left}th{background:#edf1f6}</style><h1>E-Shop | ZAP — Resumen minimizado</h1><p>${escape(result.date)} | Código global: ${exit} | Modo pasivo</p><p>Sin cuerpos, evidencias, URLs de instancias ni encabezados de autenticación. Reportes completos locales.</p>${sections}</html>`);
    console.log(`\nResultado global: ${exit}. Ver security-tests/reports/summary.json`);
    process.exitCode = exit;
}
if(require.main===module) main().catch(e=>{console.error('Error de ejecución ZAP:',e.message);process.exitCode=3;});
module.exports={policy,combined,safeSpec,summarize};
