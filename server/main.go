// Command noventa-server stores the data of the users of the Noventa app and
// serves a web dashboard of it. It is meant to sit behind a TLS reverse proxy.
package main

import (
	"bufio"
	"flag"
	"fmt"
	"log"
	"net/http"
	"os"
	"strings"
	"time"
)

func main() {
	data := flag.String("data", "data", "directory where everything is stored")
	listen := flag.String("listen", "127.0.0.1:8080", "address to listen on")
	setPassword := flag.Bool("set-password", false, "read a new password from standard input and exit")
	username := flag.String("user", rootName, "the account -set-password is for")
	without := flag.Bool("disable-2fa", false, "with -set-password, also switch two-step verification off")
	origins := flag.String("web-origins", "", "comma-separated addresses the web version of the app is served from, allowed to call this server")
	flag.Parse()

	store, err := openStore(*data)
	if err != nil {
		log.Fatal(err)
	}
	if *setPassword {
		line, _ := bufio.NewReader(os.Stdin).ReadString('\n')
		password := strings.TrimRight(line, "\r\n")
		u, found := store.userByName(*username)
		switch {
		case found:
			err = store.setPassword(u.ID, password, "", *without)
		case *username == rootName:
			_, err = store.addUser(rootName, rootName, password)
		default:
			err = errNoUser
		}
		if err != nil {
			log.Fatal(err)
		}
		fmt.Println("password set; the sessions of that account have been closed")
		return
	}
	server := &http.Server{
		Addr:              *listen,
		Handler:           allowOrigins(newHandler(store), *origins),
		ReadHeaderTimeout: 10 * time.Second,
		ReadTimeout:       2 * time.Minute,
		WriteTimeout:      2 * time.Minute,
	}
	log.Printf("listening on %s", *listen)
	log.Fatal(server.ListenAndServe())
}
