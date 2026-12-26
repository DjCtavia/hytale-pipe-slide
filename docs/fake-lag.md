# Fake lag for testing

Adds a known delay between the game and a server running on the same PC.

Both directions of a local connection are delayed, so the **round trip is twice the delay you set**.

| Round trip | Delay to set |
|---|---|
| 130 ms | 65 ms |
| 150 ms | 75 ms |
| 200 ms | 100 ms |
| 300 ms | 150 ms |

Only the Hytale port (UDP 5520) and ping are delayed.

## Windows: clumsy

Download [clumsy 0.3, 64-bit](https://github.com/jagt/clumsy/releases/download/0.3/clumsy-0.3-win64-a.zip) and unzip it. It needs administrator rights.

### Turn lag on

1. Run `clumsy.exe` and accept the administrator prompt.
2. Paste this filter:

   ```text
   outbound and loopback and (udp.DstPort == 5520 or udp.SrcPort == 5520 or icmp or icmpv6)
   ```

3. Tick **Lag**, keep **Inbound** and **Outbound** ticked, and set **Delay(ms)** from the table.
4. Press **Start**.

`outbound` is needed because Windows marks all local traffic as outbound
([clumsy manual](https://jagt.github.io/clumsy/manual.html)).

### Turn lag off

Press **Stop**, or close clumsy.

## Linux: tc netem

### Turn lag on

The number after `delay` is the delay from the table.

```bash
# Unmatched traffic goes to band 1:1. Only what the filters send to 1:3 is delayed.
sudo tc qdisc add dev lo root handle 1: prio priomap 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0
sudo tc qdisc add dev lo parent 1:3 handle 30: netem delay 75ms

# Hytale, both ways, IPv4 and IPv6 (17 = UDP)
sudo tc filter add dev lo parent 1: protocol ip prio 1 u32 match ip protocol 17 0xff match ip dport 5520 0xffff flowid 1:3
sudo tc filter add dev lo parent 1: protocol ip prio 1 u32 match ip protocol 17 0xff match ip sport 5520 0xffff flowid 1:3
sudo tc filter add dev lo parent 1: protocol ipv6 prio 2 u32 match ip6 protocol 17 0xff match ip6 dport 5520 0xffff flowid 1:3
sudo tc filter add dev lo parent 1: protocol ipv6 prio 2 u32 match ip6 protocol 17 0xff match ip6 sport 5520 0xffff flowid 1:3

# Ping (1 = ICMP, 58 = ICMPv6)
sudo tc filter add dev lo parent 1: protocol ip prio 1 u32 match ip protocol 1 0xff flowid 1:3
sudo tc filter add dev lo parent 1: protocol ipv6 prio 2 u32 match ip6 protocol 58 0xff flowid 1:3
```

To change the delay while lag is on:

```bash
sudo tc qdisc change dev lo parent 1:3 handle 30: netem delay 100ms
```

### Turn lag off

```bash
sudo tc qdisc del dev lo root
```

## Check the delay

With lag on, ping the address you join with:

```text
ping localhost
```

The time shown should be close to the round trip in the table. With lag off, it should be under 1 ms.

## Make the lag come and go

A steady lag rarely throws a player off, but a sudden change does. Turn the lag on and off during a slide, just before a corner. With the [debug log](../README.md#debug-a-slide), a line with `caught` shows each time the mod takes a player back to the pipe.
