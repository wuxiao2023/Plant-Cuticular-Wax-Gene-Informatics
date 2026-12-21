#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""蜡质版验证沙箱构建：
1) 用客户 Excel(197基因) + Functionpep + 结构域seed 生成蜡质版 os_parent.db
2) 铺 data/plantdev/{gene,domain}（domain 的 .hmm 用 hmmbuild 预生成）
3) 产出沙箱目录 sandbox/（psci_wax.jar=原jar仅替换内嵌DB, tools 软链, Pyrbre.pep.fa）
工程本体零改动。
"""
import os, shutil, sqlite3, subprocess, sys
import openpyxl

REPO = os.path.dirname(os.path.abspath(__file__))
PKG  = os.path.join(REPO, '蜡质相关基因鉴定软件')
XLSX = os.path.join(PKG, '新软件结构域文件/基因结构域信息表格.xlsx')
FNPEP= os.path.join(PKG, '新软件结构域文件/Functionpep')
DOM  = os.path.join(PKG, '新软件结构域文件/结构域')
HMMBUILD = os.path.join(REPO, 'tools/hmmer/src/hmmbuild')
PYRBRE = os.path.join(PKG, '结构域需要两个示例/Pyrbre.pep.fa')
SBX  = os.path.join(REPO, 'sandbox_wax')

def fasta_header_token(path):
    with open(path, errors='ignore') as fh:
        for line in fh:
            if line.startswith('>'):
                return line[1:].strip()
    return ''

def main():
    if os.path.exists(SBX):
        shutil.rmtree(SBX)
    os.makedirs(SBX)
    gdir = os.path.join(SBX, 'data/plantdev/gene'); os.makedirs(gdir)
    ddir = os.path.join(SBX, 'data/plantdev/domain'); os.makedirs(ddir)

    # ---- 读 Excel：继承方法列（空=沿用上一行） ----
    wb = openpyxl.load_workbook(XLSX, read_only=True, data_only=True)
    ws = wb['Sheet1']
    rows = []
    cur_method = ''
    for r in ws.iter_rows(min_row=2, values_only=True):
        gene = str(r[1]).strip() if r[1] else ''
        if not gene:
            continue
        m = str(r[0]).strip().replace('\n','') if r[0] else ''
        if m: cur_method = m
        pid  = str(r[2]).strip() if r[2] else ''          # 蛋白ID（AT/Os 号）
        fid  = str(r[3]).strip() if r[3] else ''          # 文件中ID
        pf_raw = str(r[4]).strip() if r[4] and str(r[4]).strip() not in ('','None') else ''
        pfs = [p.strip() for p in pf_raw.split(',') if p.strip()]
        rows.append(dict(gene=gene, method=cur_method, pid=pid, fid=fid, pfs=pfs))
    assert len(rows) == 197, len(rows)

    # ---- sqlite：直接复制 jar 内真库做模板（schema/索引/序列表全保真），清空基因表后重建蜡质数据 ----
    ref_db = '/tmp/psci_jar/os_parent.db'
    if not os.path.exists(ref_db):
        os.makedirs('/tmp/psci_jar', exist_ok=True)
        subprocess.run(['unzip','-o','-q',os.path.join(REPO,'psci.jar'),'-d','/tmp/psci_jar'],check=True)
    dbshim = os.path.join(SBX, 'os_parent_src.db')
    shutil.copy(ref_db, dbshim)
    db = sqlite3.connect(dbshim)
    db.executescript('''
    DELETE FROM os_gene; DELETE FROM os_gene_domain;
    DELETE FROM os_pscg_search_custom; DELETE FROM os_pscg_search_result_custom;
    DELETE FROM os_blast_out; DELETE FROM os_blast_out_content;
    DELETE FROM os_hmm_out; DELETE FROM os_hmm_out_content;
    DELETE FROM sqlite_sequence WHERE name IN ('os_gene','os_gene_domain','os_pscg_search_custom','os_pscg_search_result_custom','os_blast_out','os_blast_out_content','os_hmm_out','os_hmm_out_content');
    ''')

    # ---- 铺数据 ----
    n_gene=n_dom=0
    for row in rows:
        gene=row['gene']; pep_src=os.path.join(FNPEP, gene+'.pep')
        if not os.path.exists(pep_src):
            print('[warn] no pep:', gene); continue
        shutil.copy(pep_src, os.path.join(gdir, gene+'.pep'))
        token = fasta_header_token(pep_src).split()[0] if fasta_header_token(pep_src) else ''
        protein_id = token if token else row['fid']
        blast_only = (row['method']=='只用BLAST')
        relation = 1 if row['pfs'] else 0
        cur=db.execute('INSERT INTO os_gene(name,gene_id,protein_id,sequence_url,relation,domain_types,sort) VALUES(?,?,?,?,?,?,?)',
                       (gene,row['pid'],protein_id,'/gene/%s.pep'%gene,relation,'1',n_gene))
        gid=cur.lastrowid; n_gene+=1
        if blast_only or not row['pfs']:
            # 与旧库占位行一致：domain/url 为空 → hmmSearch 自动跳过
            db.execute('INSERT INTO os_gene_domain(gene_id,domain_type,domain,domain_url,domain_txt_url) VALUES(?,1,?,?,?)',
                       (gid,'','',''))
            continue
        gdom=os.path.join(ddir,gene); os.makedirs(gdom,exist_ok=True)
        for pf in row['pfs']:
            seed_src=os.path.join(DOM,gene,pf+'_seed.txt')
            if not os.path.exists(seed_src):
                print('[warn] no seed:',gene,pf); continue
            # hmmbuild 取 #=GF ID 作 HMM 名；改名为 PFxxxxx_seed 以对齐 plantdev 惯例与软件输出格式（PF号）
            seed_dst=os.path.join(gdom,pf+'_seed.txt')
            lines=open(seed_src,errors='ignore').read().splitlines(True)
            out=[]
            renamed=False
            for ln in lines:
                if not renamed and ln.startswith('#=GF ID'):
                    out.append('#=GF %-6s %s\n'%('ID',pf+'_seed')); renamed=True
                else:
                    out.append(ln)
            open(seed_dst,'w').writelines(out)
            hmm_dst=os.path.join(gdom,pf+'.hmm')
            r=subprocess.run([HMMBUILD,'--amino',hmm_dst,seed_dst],capture_output=True,text=True)
            if r.returncode!=0:
                print('[hmmFAIL]',gene,pf,r.stderr.strip()[:120]); continue
            db.execute('INSERT INTO os_gene_domain(gene_id,domain_type,domain,domain_url,domain_txt_url) VALUES(?,?,?,?,?)',
                       (gid,1,pf,'/domain/%s/%s.hmm'%(gene,pf),'/domain/%s/%s_seed.txt'%(gene,pf)))
            n_dom+=1
    db.commit(); db.close()
    print('[ok] genes=%s gene_domain=%s'%(n_gene,n_dom))

    # ---- 沙箱 jar：复制原 jar，仅替换内嵌 os_parent.db（不动工程任何文件） ----
    jar_dst=os.path.join(SBX,'psci_wax.jar'); shutil.copy(os.path.join(REPO,'psci.jar'),jar_dst)
    tmp=os.path.join(SBX,'_dbstage'); os.makedirs(tmp,exist_ok=True)
    shutil.copy(dbshim,os.path.join(tmp,'os_parent.db'))
    subprocess.run(['jar','uf',jar_dst,'-C',tmp,'os_parent.db'],check=True)

    # ---- tools 软链 + 输入文件 ----
    os.symlink(os.path.join(REPO,'tools'),os.path.join(SBX,'tools'))
    shutil.copy(PYRBRE,os.path.join(SBX,'Pyrbre.pep.fa'))
    print('[ok] sandbox ready:',SBX)

if __name__=='__main__':
    main()
