# Helm chart: webshell

This Helm chart installs WebShell in a Kubernetes cluster. It renders a Deployment with an Istio sidecar, a ClusterIP Service, a PersistentVolumeClaim for `/tmp`, an Istio Gateway with VirtualService and, if enabled, a cert-manager Certificate for TLS at the gateway.

## Main values (`values.yaml`)

| Key | Description | Default |
|---|---|---|
| `image.repository` / `image.tag` | Container image | `wlanboy/webshell` / `latest` |
| `replicaCount` | Number of replicas | `1` |
| `deploymentName` | Name of the Deployment and `app` label | `webshell` |
| `javaOpts` | Value for `JAVA_TOOL_OPTIONS`, replaces the default from the Dockerfile completely | `-Xms64m -Xmx192m … -XX:ActiveProcessorCount=2 …` |
| `resources` | Requests and limits of the container | Requests `100m`/`256Mi`, limits `2`/`512Mi` |
| `service.name` / `service.port` / `service.targetPort` | Service name, service port and application port in the container | `webshell-svc` / `8080` / `8001` |
| `probes.startup` / `probes.liveness` / `probes.readiness` | `periodSeconds` and `failureThreshold` of the probes on `/livez` and `/readyz` | `2`/`15`, `10`/`3`, `5`/`3` |
| `shutdown.preStopSeconds` / `appSeconds` / `bufferSeconds` | `preStop` sleep, Spring shutdown timeout and buffer. Their sum is `terminationGracePeriodSeconds` | `10` / `30` / `5` (45 s) |
| `pvc.enabled` / `pvc.size` | Create the PersistentVolumeClaim and its size | `true` / `100Mi` |
| `pvc.storageClassName` | Storage class of the claim, empty means the cluster default | `""` |
| `volume.mountPath` | Mount path of the volume in the container | `/tmp` |
| `volume.sizeLimit` | Size limit of the `emptyDir` used with `pvc.enabled: false` | `100Mi` |
| `istio.gatewayName` / `istio.gatewayNamespace` | Name of the Gateway and namespace of the TLS secret | `webshell-gw` / `istio-ingress` |
| `istio.hosts` | Hostnames for Gateway and VirtualService | `webshell.tp.lan`, `webshell.gmk.lan` |
| `istio.tls.secretName` | Name of the TLS secret for Certificate and Gateway | `webshell-tls` |
| `certManager.enabled` | Create the cert-manager Certificate and enable HTTPS at the gateway | `true` |
| `certManager.issuerRef` | Issuer of the Certificate | `ClusterIssuer` `local-ca-issuer` |

The container runs as UID 185 with a read-only root filesystem, so `/tmp` is the only writable path. With `pvc.enabled: true` the Deployment mounts the claim `pvc.name`. With `pvc.enabled: false` it mounts an `emptyDir` instead, whose content is lost when the pod restarts.

All three probes use the application port. The startup and liveness probes call `/livez`, the readiness probe calls `/readyz`. Both paths come from Spring Boot Actuator and need no login. On shutdown the pod first waits `preStopSeconds`, so that Service and gateway stop sending requests to it. Then Spring finishes the running requests.

## Install

```bash
helm install webshell . -n shells --create-namespace
```

```bash
kubectl get secret webshell-tls -n istio-ingress
kubectl get gateway,virtualservice -n shells
```

```bash
helm upgrade webshell . -n shells 
```

```bash
helm uninstall webshell -n shells
```
