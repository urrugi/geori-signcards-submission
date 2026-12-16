const allowed={domain:[],application:[':domain'],'test-support':[':domain',':application'],presentation:[':domain',':application'],'adapters:local':[':domain',':application'],'adapters:platform':[':domain',':application'],'adapters:remote':[':domain',':application'],app:[':domain',':application',':presentation',':adapters:local',':adapters:remote',':adapters:platform']};
exports.violations=function(graph){const errors=[];for(const [module,{deps,sources}] of Object.entries(graph)){
 for(const dep of deps){if(dep.startsWith(':')&&!allowed[module]?.includes(dep))errors.push(module+' -> '+dep);
 if(['domain','application'].includes(module)&&!dep.startsWith(':')&&!(module==='application'&&dep.startsWith('org.jetbrains.kotlinx:kotlinx-coroutines-core')))errors.push(module+' external '+dep);}
 for(const source of sources){if(['domain','application'].includes(module)&&/import (android|androidx|dagger|javax.inject|com.google|kotlinx.serialization)|@(Inject|Entity|Serializable)|GlobalScope|(?:Instant|LocalDate)\.now\(|UUID\.randomUUID\(|Dispatchers\.IO/.test(source))errors.push(module+' forbidden core reference');
 if(module==='presentation'&&/import (androidx.room|com.geori.adapters|com.google|.*ExoPlayer)/.test(source))errors.push('presentation bypass');}
}return errors;};
exports.dependenciesFromBuild=source=>[...source.matchAll(/\b(?:implementation|api|compileOnly|runtimeOnly)\s*\(\s*(?:project\s*\(\s*)?"([^"]+)"/g)].map(x=>x[1]);
