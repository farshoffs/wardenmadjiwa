<?php
declare(strict_types=1);
date_default_timezone_set('Asia/Kuala_Lumpur');
header('Content-Type: application/json; charset=utf-8');
header('Cache-Control: no-store');
header('X-Content-Type-Options: nosniff');
function out($data,$code=200){http_response_code($code);echo json_encode($data,JSON_UNESCAPED_UNICODE|JSON_INVALID_UTF8_SUBSTITUTE);exit;}
function db(){
  $path=getenv('WARDEN_DB');
  if(!$path) throw new RuntimeException('Set WARDEN_DB to an absolute path outside web root');
  $db=new PDO('sqlite:'.$path,null,null,[PDO::ATTR_ERRMODE=>PDO::ERRMODE_EXCEPTION]);
  $db->exec('PRAGMA busy_timeout=5000; PRAGMA foreign_keys=ON; CREATE TABLE IF NOT EXISTS wardens(id INTEGER PRIMARY KEY,name TEXT NOT NULL UNIQUE COLLATE NOCASE); CREATE TABLE IF NOT EXISTS duty(day TEXT NOT NULL,id INTEGER NOT NULL REFERENCES wardens(id) ON DELETE CASCADE,PRIMARY KEY(day,id)); CREATE TABLE IF NOT EXISTS prayer(day TEXT PRIMARY KEY,payload TEXT NOT NULL); CREATE TABLE IF NOT EXISTS attempts(ip TEXT PRIMARY KEY,n INTEGER NOT NULL,until INTEGER NOT NULL);');
  return $db;
}
function session(){session_set_cookie_params(['httponly'=>true,'secure'=>true,'samesite'=>'Strict']);session_start();}
function validDay($s){return is_string($s)&&preg_match('/^\d{4}-\d{2}-\d{2}$/D',$s)&&($d=DateTimeImmutable::createFromFormat('!Y-m-d',$s))&&$d->format('Y-m-d')===$s;}
function prayer($db,$day){
 $q=$db->prepare('SELECT payload FROM prayer WHERE day=?');$q->execute([$day]);$cached=$q->fetchColumn();if($cached)return json_decode($cached,true);
 $url='https://www.e-solat.gov.my/index.php?r=esolatApi/takwimsolat&period=month&zone=KDH02';
 $ctx=stream_context_create(['http'=>['timeout'=>5,'header'=>"Accept: application/json\r\nUser-Agent: WardenMadjiwa/1.0\r\n"]]);
 $raw=@file_get_contents($url,false,$ctx);$j=json_decode($raw?:'{}',true);$result=null;
 $q=$db->prepare('INSERT OR REPLACE INTO prayer(day,payload) VALUES(?,?)');
 foreach(($j['prayerTime']??[]) as $row){
  $date=DateTimeImmutable::createFromFormat('!d-M-Y',(string)($row['date']??''));
  if(!$date)continue;
  $p=[];foreach(['fajr','syuruk','dhuhr','asr','maghrib','isha'] as $key){$v=(string)($row[$key]??'');if(!preg_match('/^(?:[01]\d|2[0-3]):[0-5]\d(?::[0-5]\d)?$/D',$v))continue 2;$p[$key]=substr($v,0,5);}
  $d=$date->format('Y-m-d');$q->execute([$d,json_encode($p)]);if($d===$day)$result=$p;
 }return $result;
}
try{
 $db=db();$a=$_GET['action']??'dashboard';$method=$_SERVER['REQUEST_METHOD'];$today=date('Y-m-d');
 if($a==='dashboard'&&$method==='GET'){
  $q=$db->prepare('SELECT name FROM wardens JOIN duty ON wardens.id=duty.id WHERE day=? ORDER BY name');$q->execute([$today]);
  out(['date'=>$today,'wardens'=>$q->fetchAll(PDO::FETCH_COLUMN),'prayer'=>prayer($db,$today),'zone'=>'KDH02']);
 }
 session();$b=$method==='POST'?json_decode(file_get_contents('php://input'),true):[];if(!is_array($b))out(['error'=>'Data tidak sah'],400);
 if($a==='login'&&$method==='POST'){
  $hash=getenv('WARDEN_PASSWORD_HASH');if(!$hash)out(['error'=>'Pentadbir belum dikonfigurasi'],503);
  $ip=hash('sha256',$_SERVER['REMOTE_ADDR']??'unknown');$q=$db->prepare('SELECT n,until FROM attempts WHERE ip=?');$q->execute([$ip]);$attempt=$q->fetch(PDO::FETCH_ASSOC);$now=time();
  if($attempt&&$attempt['until']>$now&&$attempt['n']>=5)out(['error'=>'Terlalu banyak percubaan. Cuba lagi dalam 5 minit.'],429);
  if(!password_verify((string)($b['password']??''),$hash)){
   $n=$attempt&&$attempt['until']>$now?(int)$attempt['n']+1:1;
   $db->prepare('INSERT OR REPLACE INTO attempts VALUES(?,?,?)')->execute([$ip,$n,$now+300]);out(['error'=>'Kata laluan salah'],401);
  }
  $db->prepare('DELETE FROM attempts WHERE ip=?')->execute([$ip]);session_regenerate_id(true);$_SESSION=['admin'=>true,'csrf'=>bin2hex(random_bytes(32))];out(['ok'=>true]);
 }
 if(empty($_SESSION['admin']))out(['error'=>'Sila log masuk'],401);
 if($a==='admin'&&$method==='GET'){
  $day=$_GET['date']??$today;if(!validDay($day))out(['error'=>'Tarikh tidak sah'],400);
  $q=$db->prepare('SELECT id FROM duty WHERE day=?');$q->execute([$day]);
  $month=substr($day,0,7);
  $s=$db->prepare("SELECT day,COUNT(*) AS total FROM duty WHERE substr(day,1,7)=? GROUP BY day ORDER BY day");$s->execute([$month]);
  out(['csrf'=>$_SESSION['csrf'],'today'=>$today,'wardens'=>$db->query('SELECT id,name FROM wardens ORDER BY name')->fetchAll(PDO::FETCH_ASSOC),'selected'=>array_map('intval',$q->fetchAll(PDO::FETCH_COLUMN)),'days'=>$s->fetchAll(PDO::FETCH_ASSOC)]);
 }
 if($method!=='POST')out(['error'=>'Kaedah tidak sah'],405);
 if(!is_string($b['csrf']??null)||!hash_equals($_SESSION['csrf'],$b['csrf']))out(['error'=>'Sesi tidak sah'],403);
 if($a==='logout'){$_SESSION=[];session_destroy();out(['ok'=>true]);}
 if($a==='add'||$a==='rename'){
  $name=trim((string)($b['name']??''));if($name===''||strlen($name)>200||preg_match('/[\x00-\x1f]/',$name))out(['error'=>'Nama tidak sah'],400);
  $q=$db->prepare('SELECT id FROM wardens WHERE name=? AND id<>?');$q->execute([$name,$a==='rename'?(int)($b['id']??0):0]);if($q->fetchColumn())out(['error'=>'Nama sudah wujud'],409);
  if($a==='add')$db->prepare('INSERT INTO wardens(name) VALUES(?)')->execute([$name]);else $db->prepare('UPDATE wardens SET name=? WHERE id=?')->execute([$name,(int)($b['id']??0)]);out(['ok'=>true]);
 }
 if($a==='delete'){$db->prepare('DELETE FROM wardens WHERE id=?')->execute([(int)($b['id']??0)]);out(['ok'=>true]);}
 if($a==='schedule'){
  $day=$b['date']??null;$ids=$b['ids']??null;
  if(!validDay($day)||!is_array($ids)||count($ids)>30)out(['error'=>'Pilihan tidak sah'],400);
  $ids=array_values(array_unique($ids));foreach($ids as $id){if(!is_int($id)||$id<=0)out(['error'=>'Warden tidak sah'],400);}
  $db->beginTransaction();try{$db->prepare('DELETE FROM duty WHERE day=?')->execute([$day]);$q=$db->prepare('INSERT INTO duty VALUES(?,?)');foreach($ids as $id)$q->execute([$day,$id]);$db->commit();}catch(Throwable $e){$db->rollBack();out(['error'=>'Jadual gagal disimpan'],400);}out(['ok'=>true]);
 }out(['error'=>'Tidak dijumpai'],404);
}catch(Throwable $e){error_log($e->getMessage());out(['error'=>'Ralat pelayan. Semak konfigurasi.'],500);}
