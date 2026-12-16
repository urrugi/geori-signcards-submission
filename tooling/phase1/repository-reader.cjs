'use strict';
const fs=require('node:fs/promises');const path=require('node:path');
const {safePath}=require('./baseline.cjs');
function repositoryReader(root){
  return async relative=>{
    if(!safePath(relative))throw new Error('Invalid repository-relative path');
    const base=await fs.realpath(root);const file=await fs.realpath(path.join(base,relative));
    const rel=path.relative(base,file);
    if(rel.startsWith('..'+path.sep)||rel==='..'||path.isAbsolute(rel))throw new Error('Path outside repository');
    return fs.readFile(file);
  };
}
module.exports={repositoryReader};
