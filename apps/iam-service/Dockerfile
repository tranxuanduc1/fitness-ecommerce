FROM golang:1.24-alpine AS build

WORKDIR /src
COPY go.mod go.sum* ./
RUN go mod download
COPY . .
RUN CGO_ENABLED=0 GOOS=linux go build -trimpath -ldflags="-s -w" -o /out/iam-service ./cmd/api

FROM alpine:3.21
RUN addgroup -S iam && adduser -S -G iam iam
WORKDIR /app
COPY --from=build /out/iam-service /usr/local/bin/iam-service
USER iam
EXPOSE 8083
ENTRYPOINT ["iam-service"]
