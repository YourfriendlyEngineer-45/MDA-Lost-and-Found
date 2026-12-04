javac -d bin src/monlimar/*.java
nohup java -cp bin monlimar.SimpleLostAndFound > server.log 2>&1 &
