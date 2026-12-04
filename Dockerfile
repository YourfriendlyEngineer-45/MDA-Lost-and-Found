FROM eclipse-temurin:17-jdk
WORKDIR /app
COPY src ./src
COPY WebContent ./WebContent
RUN javac -d bin src/monlimar/*.java
ENV PORT=8000
EXPOSE 8000
CMD ["java", "-cp", "bin", "monlimar.SimpleLostAndFound"]
