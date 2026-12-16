const {test}=require('node:test');const assert=require('node:assert/strict');const {violations}=require('./architecture.cjs');
test('domain must reject Android dependency',()=>assert(violations({domain:{deps:['androidx.room:room-runtime'],sources:[]}}).length));
test('presentation must reject adapter dependency',()=>assert(violations({presentation:{deps:[':adapters:local'],sources:[]}}).length));
test('domain must reject Hilt annotations',()=>assert(violations({domain:{deps:[],sources:['import javax.inject.Inject']}}).length));
test('application must reject real system time',()=>assert(violations({application:{deps:[],sources:['val now=Instant.now()']}}).length));
test('domain must reject coroutine framework dependency',()=>assert(violations({domain:{deps:['org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2'],sources:[]}}).length));
const {dependenciesFromBuild}=require('./architecture.cjs');
test('api declaration cannot bypass the dependency checker',()=>assert.deepEqual(dependenciesFromBuild('api(project(":adapters:local"))'),[':adapters:local']));
