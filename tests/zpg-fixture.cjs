const Z=require('../web/zpg-core.js');
exports.finish=(s,f)=>{if(!f.zpg)Z.initialize(f,Date.now(),0);const at=f.zpg.deathAt;Z.tick(s,at);Z.openNotice(s,f.id,at);Z.acknowledge(s,f.id,at);Z.claim(s,f.id,'payment',at);Z.claim(s,f.id,'ticket',at);return f};

